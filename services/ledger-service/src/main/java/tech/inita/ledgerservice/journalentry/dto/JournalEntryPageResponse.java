package tech.inita.ledgerservice.journalentry.dto;

import java.util.List;

public record JournalEntryPageResponse(
        List<JournalEntryDetailResponse> content,
        Integer page,
        Integer size,
        Long totalElements,
        Integer totalPages
) {
}
