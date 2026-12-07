package tech.inita.ledgerservice.reservation.dto;

import jakarta.validation.constraints.NotNull;
import tech.inita.ledgerservice.validation.ValidAmount;
import tech.inita.ledgerservice.validation.ValidCurrency;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateReservationRequest(
        @NotNull
        UUID paymentId,

        @NotNull
        UUID accountId,

        @ValidAmount
        BigDecimal amount,

        @ValidCurrency
        String currency
) {
}
