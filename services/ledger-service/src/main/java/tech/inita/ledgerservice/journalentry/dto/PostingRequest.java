package tech.inita.ledgerservice.journalentry.dto;

import jakarta.validation.constraints.NotNull;
import tech.inita.ledgerservice.journalentry.command.PostingCommand;
import tech.inita.ledgerservice.posting.PostingSide;
import tech.inita.ledgerservice.validation.ValidAmount;

import java.math.BigDecimal;
import java.util.UUID;

public record PostingRequest(

        @NotNull
        UUID accountId,

        @NotNull
        PostingSide side,

        @ValidAmount
        BigDecimal amount
) {
    public PostingCommand toCommand() {
        return new PostingCommand(
                accountId,
                side,
                amount
        );
    }
}
