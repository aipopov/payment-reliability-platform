package tech.inita.ledgerservice.journalentry;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tech.inita.ledgerservice.LedgerHttpHeaders;
import tech.inita.ledgerservice.journalentry.dto.CreateJournalEntryRequest;
import tech.inita.ledgerservice.journalentry.dto.JournalEntryDetailResponse;
import tech.inita.ledgerservice.journalentry.dto.JournalEntryPageResponse;

import java.util.UUID;

@RestController
@RequestMapping("/internal/v1/journal-entries")
@RequiredArgsConstructor
public class JournalEntryController {

    private final JournalEntryService journalEntryService;

    @PostMapping
    public ResponseEntity<JournalEntryDetailResponse> postJournalEntry(
            @Valid @RequestBody CreateJournalEntryRequest request,
            @RequestHeader(LedgerHttpHeaders.IDEMPOTENCY_KEY_HEADER) @NotBlank String idempotencyKey
    ) {
        JournalEntryDetailResponse response = journalEntryService.postJournalEntry(request.toCommand(), idempotencyKey);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<JournalEntryDetailResponse> getJournalEntry(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(journalEntryService.getJournalEntry(id));
    }

    @GetMapping("")
    public ResponseEntity<JournalEntryPageResponse> getJournalEntries(
            @RequestParam(defaultValue = "0")
            @Min(0) int page,

            @RequestParam(defaultValue = "20")
            @Min(1) @Max(100) int size
    ) {
        return ResponseEntity.ok(
                journalEntryService.getJournalEntries(page, size)
        );
    }
}
