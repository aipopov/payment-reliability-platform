package tech.inita.ledgerservice.reservation.projection;

import tech.inita.ledgerservice.reservation.ReservationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ReservationResponseProjection (
    UUID id,
    UUID paymentId,
    UUID availableAccountId,
    ReservationStatus status,
    BigDecimal amount,
    String currency,
    UUID reserveJournalEntryId,
    UUID captureJournalEntryId,
    UUID releaseJournalEntryId,
    Instant createdAt
) {}