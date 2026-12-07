package tech.inita.ledgerservice.account.exception;

import tech.inita.ledgerservice.account.AccountType;
import tech.inita.ledgerservice.account.OwnerType;

import java.util.UUID;

public class AccountNotFoundException extends RuntimeException {
    public AccountNotFoundException(UUID accountId) {
        super("Account not found:" + accountId);
    }

    public AccountNotFoundException(OwnerType ownerType,
                                    UUID ownerId,
                                    AccountType accountType,
                                    String currency) {
        super("Account not found: ownerType = %s, ownerId = %s, accountType = %s, currency = %s"
                .formatted(ownerType, ownerId, accountType, currency));
    }
}
