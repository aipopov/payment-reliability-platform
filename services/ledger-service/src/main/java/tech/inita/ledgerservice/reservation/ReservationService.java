package tech.inita.ledgerservice.reservation;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.inita.ledgerservice.account.Account;
import tech.inita.ledgerservice.account.AccountRepository;
import tech.inita.ledgerservice.account.AccountType;
import tech.inita.ledgerservice.account.OwnerType;
import tech.inita.ledgerservice.account.exception.AccountNotFoundException;
import tech.inita.ledgerservice.journalentry.JournalEntryService;
import tech.inita.ledgerservice.journalentry.JournalEntryType;
import tech.inita.ledgerservice.journalentry.command.PostJournalEntryCommand;
import tech.inita.ledgerservice.journalentry.command.PostingCommand;
import tech.inita.ledgerservice.journalentry.dto.JournalEntryDetailResponse;
import tech.inita.ledgerservice.posting.PostingSide;
import tech.inita.ledgerservice.reservation.command.CreateReservationCommand;
import tech.inita.ledgerservice.reservation.dto.ReservationResponse;
import tech.inita.ledgerservice.reservation.exception.ReservationAlreadyCompletedException;
import tech.inita.ledgerservice.reservation.exception.ReservationAlreadyExistsException;
import tech.inita.ledgerservice.reservation.exception.ReservationNotFoundException;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private static final String REFERENCE_TYPE = "PAYMENT";

    private final ReservationRepository reservationRepository;
    private final AccountRepository accountRepository;
    private final JournalEntryService journalEntryService;
    private final Clock clock;

    @Value("${ledger.platform-owner-id}")
    private UUID platformOwnerId;

    @Transactional
    public Reservation createReservation(
            CreateReservationCommand command,
            String idempotencyKey
    ) {
        var existingReservation = reservationRepository
                .findByPaymentId(command.paymentId());

        if (existingReservation.isPresent()) {
            Reservation existing = existingReservation.get();

            validateSameReservation(existing, command);

            return existing;
        }

        Account availableAccount = accountRepository
                .findById(command.accountId())
                .orElseThrow(() -> new AccountNotFoundException(command.accountId()));

        validateAvailableAccount(availableAccount, command);

        Account reservedAccount = findAccount(
                availableAccount.getOwnerType(),
                availableAccount.getOwnerId(),
                AccountType.RESERVED,
                command.currency()
        );

        Account cashAccount = findAccount(
                OwnerType.PLATFORM,
                platformOwnerId,
                AccountType.CASH,
                command.currency()
        );

        JournalEntryDetailResponse journalEntry =
                journalEntryService.postJournalEntry(
                        new PostJournalEntryCommand(
                                JournalEntryType.PAYMENT_RESERVE,
                                command.currency(),
                                REFERENCE_TYPE,
                                command.paymentId(),
                                "Reserve funds for payment " + command.paymentId(),
                                List.of(
                                        new PostingCommand(
                                                availableAccount.getId(),
                                                PostingSide.DEBIT,
                                                command.amount()
                                        ),
                                        new PostingCommand(
                                                reservedAccount.getId(),
                                                PostingSide.CREDIT,
                                                command.amount()
                                        )
                                )
                        ),
                        idempotencyKey
                );

        Reservation reservation = Reservation.create(
                command.paymentId(),
                availableAccount.getId(),
                reservedAccount.getId(),
                cashAccount.getId(),
                command.amount(),
                command.currency(),
                journalEntry.id(),
                Instant.now(clock)
        );

        return reservationRepository.save(reservation);
    }

    @Transactional
    public Reservation captureReservation(
            UUID reservationId,
            String idempotencyKey
    ) {
        Reservation reservation = getReservationForUpdate(reservationId);

        ensureReserved(reservation);

        JournalEntryDetailResponse journalEntry =
                journalEntryService.postJournalEntry(
                        new PostJournalEntryCommand(
                                JournalEntryType.PAYMENT_CAPTURE,
                                reservation.getCurrency(),
                                REFERENCE_TYPE,
                                reservation.getPaymentId(),
                                "Capture funds for payment " + reservation.getPaymentId(),
                                List.of(
                                        new PostingCommand(
                                                reservation.getReservedAccountId(),
                                                PostingSide.DEBIT,
                                                reservation.getAmount()
                                        ),
                                        new PostingCommand(
                                                reservation.getCashAccountId(),
                                                PostingSide.CREDIT,
                                                reservation.getAmount()
                                        )
                                )
                        ),
                        idempotencyKey
                );

        reservation.capture(
                journalEntry.id(),
                Instant.now(clock)
        );

        return reservation;
    }

    @Transactional
    public Reservation releaseReservation(
            UUID reservationId,
            String idempotencyKey
    ) {
        Reservation reservation = getReservationForUpdate(reservationId);

        ensureReserved(reservation);

        JournalEntryDetailResponse journalEntry =
                journalEntryService.postJournalEntry(
                        new PostJournalEntryCommand(
                                JournalEntryType.PAYMENT_RELEASE,
                                reservation.getCurrency(),
                                REFERENCE_TYPE,
                                reservation.getPaymentId(),
                                "Release funds for payment " + reservation.getPaymentId(),
                                List.of(
                                        new PostingCommand(
                                                reservation.getReservedAccountId(),
                                                PostingSide.DEBIT,
                                                reservation.getAmount()
                                        ),
                                        new PostingCommand(
                                                reservation.getAvailableAccountId(),
                                                PostingSide.CREDIT,
                                                reservation.getAmount()
                                        )
                                )
                        ),
                        idempotencyKey
                );

        reservation.release(
                journalEntry.id(),
                Instant.now(clock)
        );

        return reservation;
    }

    private Reservation getReservationForUpdate(UUID reservationId) {
        return reservationRepository.findByIdForUpdate(reservationId)
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
    }

    private Account findAccount(
            OwnerType ownerType,
            UUID ownerId,
            AccountType accountType,
            String currency
    ) {
        return accountRepository
                .findByOwnerTypeAndOwnerIdAndAccountTypeAndCurrency(
                        ownerType,
                        ownerId,
                        accountType,
                        currency
                )
                .orElseThrow(() -> new AccountNotFoundException(
                        ownerType,
                        ownerId,
                        accountType,
                        currency
                ));
    }

    private void validateAvailableAccount(
            Account account,
            CreateReservationCommand command
    ) {
        if (account.getAccountType() != AccountType.AVAILABLE) {
            throw new IllegalArgumentException(
                    "Reservation requires an AVAILABLE account"
            );
        }

        if (!account.getCurrency().equals(command.currency())) {
            throw new IllegalArgumentException(
                    "Account currency does not match reservation currency"
            );
        }
    }

    private void validateSameReservation(
            Reservation existing,
            CreateReservationCommand command
    ) {
        boolean sameRequest =
                existing.getAvailableAccountId().equals(command.accountId())
                        && existing.getAmount().compareTo(command.amount()) == 0
                        && existing.getCurrency().equals(command.currency());

        if (!sameRequest) {
            throw new ReservationAlreadyExistsException(command.paymentId());
        }
    }

    private void ensureReserved(Reservation reservation) {
        if (reservation.getStatus() != ReservationStatus.RESERVED) {
            throw new ReservationAlreadyCompletedException(
                    reservation.getId(),
                    reservation.getStatus()
            );
        }
    }

    @Transactional(readOnly = true)
    public ReservationResponse getById(UUID reservationId) {
        return reservationRepository.findResponseById(reservationId)
                .map(ReservationResponse::from)
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
    }

}
