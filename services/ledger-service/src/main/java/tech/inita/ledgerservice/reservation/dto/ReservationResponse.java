package tech.inita.ledgerservice.reservation.dto;

import tech.inita.ledgerservice.reservation.Reservation;
import tech.inita.ledgerservice.reservation.ReservationStatus;
import tech.inita.ledgerservice.reservation.projection.ReservationResponseProjection;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ReservationResponse(
        UUID id,
        UUID paymentId,
        UUID accountId, //available-account
        ReservationStatus status,
        BigDecimal amount,
        String currency,
        UUID reserveJournalEntryId,
        UUID captureJournalEntryId,
        UUID releaseJournalEntryId,
        Instant createdAt
) {

    public static ReservationResponse from(Reservation reservation) {
        return new ReservationResponse(
                reservation.getId(),
                reservation.getPaymentId(),
                reservation.getAvailableAccountId(),
                reservation.getStatus(),
                reservation.getAmount(),
                reservation.getCurrency(),
                reservation.getReserveJournalEntryId(),
                reservation.getCaptureJournalEntryId(),
                reservation.getReleaseJournalEntryId(),
                reservation.getCreatedAt()
        );
    }

    public static ReservationResponse from(ReservationResponseProjection projection) {
        return new ReservationResponse(
                projection.id(),
                projection.paymentId(),
                projection.availableAccountId(),
                projection.status(),
                projection.amount(),
                projection.currency(),
                projection.reserveJournalEntryId(),
                projection.captureJournalEntryId(),
                projection.releaseJournalEntryId(),
                projection.createdAt()
        );
    }
}
