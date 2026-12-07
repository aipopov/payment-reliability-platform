package tech.inita.ledgerservice.reservation.dto;

import tech.inita.ledgerservice.reservation.Reservation;
import tech.inita.ledgerservice.reservation.ReservationStatus;

import java.time.Instant;
import java.util.UUID;

public record ReservationOperationResponse(
        UUID reservationId,
        UUID paymentId,
        ReservationStatus status,
        UUID journalEntryId,
        Instant completeAt
) {
    public static ReservationOperationResponse from(Reservation reservation, UUID createdJournalEntryId) {
        return new ReservationOperationResponse(
                reservation.getId(),
                reservation.getPaymentId(),
                reservation.getStatus(),
                createdJournalEntryId,
                reservation.getCompletedAt()
        );
    }
}
