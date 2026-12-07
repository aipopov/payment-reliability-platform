package tech.inita.ledgerservice.journalentry.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tech.inita.ledgerservice.journalentry.JournalEntryType;
import tech.inita.ledgerservice.journalentry.command.PostJournalEntryCommand;
import tech.inita.ledgerservice.validation.ValidCurrency;

import java.util.List;
import java.util.UUID;

public record CreateJournalEntryRequest(

        @NotNull
        JournalEntryType entryType,

        @ValidCurrency
        String currency,

        @NotNull
        @Size(max = 40)
        String referenceType,

        @NotNull
        UUID referenceId,

        @NotBlank
        @Size(max = 500)
        String description,

        @NotEmpty
        @Size(min = 2, max = 100)
        List<@NotNull @Valid PostingRequest> postings

) {

    public PostJournalEntryCommand toCommand() {
        return new PostJournalEntryCommand(
                entryType,
                currency,
                referenceType,
                referenceId,
                description,
                postings.stream().map(PostingRequest::toCommand).toList()
        );
    }
}
