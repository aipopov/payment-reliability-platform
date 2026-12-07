package tech.inita.ledgerservice.journalentry;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.inita.ledgerservice.account.Account;
import tech.inita.ledgerservice.account.AccountLockManager;
import tech.inita.ledgerservice.idempotency.IdempotencyResult;
import tech.inita.ledgerservice.idempotency.IdempotencyScopes;
import tech.inita.ledgerservice.idempotency.IdempotencyService;
import tech.inita.ledgerservice.idempotency.RequestHashService;
import tech.inita.ledgerservice.journalentry.command.PostJournalEntryCommand;
import tech.inita.ledgerservice.journalentry.command.PostingCommand;
import tech.inita.ledgerservice.journalentry.dto.JournalEntryDetailResponse;
import tech.inita.ledgerservice.journalentry.dto.JournalEntryPageResponse;
import tech.inita.ledgerservice.journalentry.dto.PostingResponse;
import tech.inita.ledgerservice.journalentry.exception.JournalEntryNotFoundException;
import tech.inita.ledgerservice.journalentry.exception.UnbalancedJournalEntryException;
import tech.inita.ledgerservice.journalentry.projection.JournalEntryProjection;
import tech.inita.ledgerservice.posting.Posting;
import tech.inita.ledgerservice.posting.PostingRepository;
import tech.inita.ledgerservice.posting.projection.PostingProjection;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class JournalEntryService {
    private final JournalEntryRepository journalEntryRepository;
    private final PostingRepository postingRepository;
    private final AccountLockManager accountLockManager;
    private final RequestHashService requestHashService;
    private final IdempotencyService idempotencyService;
    private final ObjectMapper objectMapper;

    private void validateAccountCurrencies(PostJournalEntryCommand command, List<Account> accounts) {
        for (Account account : accounts) {
            if (!account.getCurrency().equals(command.currency())) {
                throw new IllegalArgumentException(
                        "Account currency does not match journal entry currency: "
                                + account.getId()
                );
            }
        }
    }

    private void validatePostingLines(PostJournalEntryCommand command) {
        BigDecimal debitTotal = BigDecimal.ZERO;
        BigDecimal creditTotal = BigDecimal.ZERO;

        for (PostingCommand line : command.postings()) {
            if (line.side() == null || line.amount() == null
                    || line.amount().signum() <= 0) {
                throw new IllegalArgumentException("Posting side and positive amount are required");
            }

            switch (line.side()) {
                case DEBIT -> debitTotal = debitTotal.add(line.amount());
                case CREDIT -> creditTotal = creditTotal.add(line.amount());
            }
        }

        if (debitTotal.compareTo(creditTotal) != 0) throw new UnbalancedJournalEntryException(debitTotal, creditTotal);
    }

    private JournalEntry createJournalEntry(PostJournalEntryCommand command) {
        return journalEntryRepository.save(JournalEntry.create(
                command.entryType(),
                command.currency(),
                command.referenceType(),
                command.referenceId(),
                command.description()
        ));
    }

    private List<Posting> applyPostings(
            PostJournalEntryCommand command,
            JournalEntry journalEntry,
            List<Account> accounts
    ) {
        List<Posting> postings = new java.util.ArrayList<>(command.postings().size());

        Map<UUID, Account> accountsById = accounts.stream()
                .collect(Collectors.toMap(Account::getId, Function.identity()));

        for (int i = 0; i < command.postings().size(); i++) {
            PostingCommand line = command.postings().get(i);
            Account account = accountsById.get(line.accountId());
            Posting posting = Posting.create(journalEntry, account, i + 1, line.side(), line.amount());
            account.applyPosting(line.side(), line.amount());
            postings.add(posting);
        }

        postingRepository.saveAll(postings);

        return postings;
    }

    private List<Account> lockAccounts(PostJournalEntryCommand command) {
        List<UUID> accountIds = command.postings().stream()
                .map(PostingCommand::accountId)
                .toList();

        return accountLockManager.lockAccounts(accountIds);
    }

    private IdempotencyResult acquireIdempotency(PostJournalEntryCommand command, String idempotencyKey) {
        String requestHash = requestHashService.hash(command);
        return idempotencyService.acquire(IdempotencyScopes.LEDGER_POST_JOURNAL_ENTRY, idempotencyKey, requestHash);
    }

    private void completeIdempotency(
            IdempotencyResult idempotencyResult,
            JournalEntry journalEntry
    ) {
        JsonNode responsePayload = objectMapper.valueToTree(Map.of("journalEntryId", journalEntry.getId()));
        idempotencyService.complete(idempotencyResult.record(), journalEntry.getId(), responsePayload);
    }

    @Transactional
    public JournalEntryDetailResponse postJournalEntry(
            PostJournalEntryCommand command,
            String idempotencyKey
    ) {
        validatePostingLines(command);

        IdempotencyResult idempotencyResult = acquireIdempotency(command, idempotencyKey);
        if (!idempotencyResult.newlyCreated()) {
            UUID journalEntryId = idempotencyResult.record().getJournalEntryId();

            if (journalEntryId == null) {
                throw new IllegalStateException("Idempotency record has no associated journal entry");
            }

            return getJournalEntry(journalEntryId);
        }

        List<Account> accounts = lockAccounts(command);

        validateAccountCurrencies(command, accounts);

        JournalEntry journalEntry = createJournalEntry(command);

        List<Posting> postings = applyPostings(command, journalEntry, accounts);

        journalEntry.post();

        completeIdempotency(idempotencyResult, journalEntry);

        return JournalEntryDetailResponse.from(journalEntry, postings);
    }

    private JournalEntryDetailResponse toDetailResponse(
            JournalEntryProjection entry,
            List<PostingResponse> postings
    ) {
        return new JournalEntryDetailResponse(
                entry.id(),
                entry.entryType(),
                entry.status(),
                entry.currency(),
                entry.referenceType(),
                entry.referenceId(),
                entry.reversesEntryId(),
                entry.description(),
                postings,
                entry.createdAt(),
                entry.postedAt()
        );
    }

    @Transactional(readOnly = true)
    public JournalEntryDetailResponse getJournalEntry(UUID id) {
        JournalEntryProjection journalEntry = journalEntryRepository
                .findProjectionById(id)
                .orElseThrow(() -> new JournalEntryNotFoundException(id));

        List<PostingProjection> postings =
                postingRepository.findAllProjectedByJournalEntryIds(List.of(id));

        return JournalEntryDetailResponse.from(journalEntry, postings);
    }

    @Transactional(readOnly = true)
    public JournalEntryPageResponse getJournalEntries(int page, int size) {

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );
        Page<JournalEntryProjection> journalEntries =
                journalEntryRepository.findAllProjected(pageable);

        if (journalEntries.isEmpty()) {
            return new JournalEntryPageResponse(
                    List.of(),
                    journalEntries.getNumber(),
                    journalEntries.getSize(),
                    journalEntries.getTotalElements(),
                    journalEntries.getTotalPages()
            );
        }

        List<UUID> ids = journalEntries.getContent().stream()
                .map(JournalEntryProjection::id)
                .toList();

        List<PostingProjection> postings = postingRepository.findAllProjectedByJournalEntryIds(ids);
        Map<UUID, List<PostingProjection>> postingsByJournalEntryId = postings.stream()
                        .collect(Collectors.groupingBy(PostingProjection::journalEntryId));


        List<JournalEntryDetailResponse> content =
                journalEntries.getContent().stream().map(entry -> toDetailResponse(
                        entry,
                        postingsByJournalEntryId.getOrDefault(entry.id(), List.of())
                                .stream()
                                .map(PostingResponse::from)
                                .toList()
                )).collect(Collectors.toList());

        return new JournalEntryPageResponse(
                content,
                journalEntries.getNumber(),
                journalEntries.getSize(),
                journalEntries.getTotalElements(),
                journalEntries.getTotalPages()
        );
    }
}