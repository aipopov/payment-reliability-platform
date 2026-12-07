package tech.inita.ledgerservice.journalentry.dto;

import tech.inita.ledgerservice.journalentry.JournalEntryStatus;
import tech.inita.ledgerservice.journalentry.JournalEntryType;

import java.time.Instant;
import java.util.UUID;

public record JournalEntriesRequest(
        String referenceType,
        UUID referenceId,
        JournalEntryType entryType,
        JournalEntryStatus status,
        Instant createdFrom,
        Instant createdTo,
        Integer page,
        Integer size,
        String sort
) {
}
