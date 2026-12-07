package tech.inita.ledgerservice.reservation.command;

import tech.inita.ledgerservice.reservation.dto.CreateReservationRequest;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;
import java.util.UUID;

public record CreateReservationCommand(
        UUID paymentId,
        UUID accountId,
        BigDecimal amount,
        String currency
) {

    public CreateReservationCommand {
        Objects.requireNonNull(paymentId, "Payment ID must not be null");
        Objects.requireNonNull(accountId, "Account ID must not be null");
        Objects.requireNonNull(amount, "Amount must not be null");
        Objects.requireNonNull(currency, "Currency must not be null");

        if (amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Reservation amount must be greater than zero"
            );
        }

        currency = Currency.getInstance(currency).getCurrencyCode();
    }

    public static CreateReservationCommand from(CreateReservationRequest request) {
        return new CreateReservationCommand(
                request.paymentId(),
                request.accountId(),
                request.amount(),
                request.currency()
        );
    }
}
