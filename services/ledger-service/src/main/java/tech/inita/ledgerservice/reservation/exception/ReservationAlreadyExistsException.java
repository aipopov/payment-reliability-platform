package tech.inita.ledgerservice.reservation.exception;

import java.util.UUID;

public class ReservationAlreadyExistsException extends RuntimeException {

    public ReservationAlreadyExistsException(UUID paymentId) {
        super("Reservation already exist for paymentId = %s".formatted(paymentId));
    }

}
