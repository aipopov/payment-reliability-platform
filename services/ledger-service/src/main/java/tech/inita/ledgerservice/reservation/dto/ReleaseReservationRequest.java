package tech.inita.ledgerservice.reservation.dto;

import java.util.UUID;

public record ReleaseReservationRequest(
        UUID paymentId,
        String reason
) {
}
