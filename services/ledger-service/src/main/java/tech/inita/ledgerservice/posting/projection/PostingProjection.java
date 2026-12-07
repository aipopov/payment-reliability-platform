package tech.inita.ledgerservice.posting.projection;

import tech.inita.ledgerservice.posting.PostingSide;

import java.math.BigDecimal;
import java.util.UUID;

public record PostingProjection(
        UUID id,
        UUID journalEntryId,
        UUID accountId,
        PostingSide side,
        BigDecimal amount
) {}