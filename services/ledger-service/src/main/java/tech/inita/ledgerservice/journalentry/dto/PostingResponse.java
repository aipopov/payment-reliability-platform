package tech.inita.ledgerservice.journalentry.dto;

import tech.inita.ledgerservice.posting.Posting;
import tech.inita.ledgerservice.posting.PostingSide;
import tech.inita.ledgerservice.posting.projection.PostingProjection;

import java.math.BigDecimal;
import java.util.UUID;

public record PostingResponse(
        UUID accountId,
        PostingSide side,
        BigDecimal amount
) {
    public static PostingResponse from(Posting posting) {
        return new PostingResponse(
                posting.getAccountId(),
                posting.getSide(),
                posting.getAmount()
        );
    }

    public static PostingResponse from(PostingProjection posting) {
        return new PostingResponse(
                posting.accountId(),
                posting.side(),
                posting.amount()
        );
    }
}
