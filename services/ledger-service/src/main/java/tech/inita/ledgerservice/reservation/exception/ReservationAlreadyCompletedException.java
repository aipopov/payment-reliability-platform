package tech.inita.ledgerservice.reservation.exception;

import tech.inita.ledgerservice.reservation.ReservationStatus;

import java.util.UUID;

public class ReservationAlreadyCompletedException extends RuntimeException {

    public ReservationAlreadyCompletedException(UUID reservationId, ReservationStatus status) {
        super("Reservation already completed: id = %s, status = %s".formatted(reservationId, status));
    }

}
