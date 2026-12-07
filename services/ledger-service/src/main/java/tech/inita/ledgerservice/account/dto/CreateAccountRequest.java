package tech.inita.ledgerservice.account.dto;

import jakarta.validation.constraints.NotNull;
import tech.inita.ledgerservice.account.AccountType;
import tech.inita.ledgerservice.account.OwnerType;
import tech.inita.ledgerservice.validation.ValidCurrency;

import java.util.UUID;

public record CreateAccountRequest(

        @NotNull
        OwnerType ownerType,

        @NotNull
        UUID ownerId,

        @NotNull
        AccountType accountType,

        @ValidCurrency
        String currency,

        boolean allowNegative

) {
}
