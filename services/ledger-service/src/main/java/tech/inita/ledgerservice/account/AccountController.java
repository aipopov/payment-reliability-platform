package tech.inita.ledgerservice.account;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tech.inita.ledgerservice.account.dto.AccountBalanceResponse;
import tech.inita.ledgerservice.account.dto.AccountResponse;
import tech.inita.ledgerservice.account.dto.CreateAccountRequest;

import java.util.UUID;

@RestController
@RequestMapping("/internal/v1/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(
            @Valid @RequestBody CreateAccountRequest request
    ) {
        Account account = accountService.createAccount(
                request.ownerType(),
                request.ownerId(),
                request.accountType(),
                request.currency(),
                request.allowNegative()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(AccountResponse.from(account));
    }

    @GetMapping("/{accountId}")
    public ResponseEntity<AccountResponse> getById(@PathVariable("accountId") UUID accountId) {
        Account response = accountService.getById(accountId);
        return ResponseEntity.status(HttpStatus.OK).body(AccountResponse.from(response));
    }

    @GetMapping("/{accountId}/balance")
    public ResponseEntity<AccountBalanceResponse> getAccountBalance(@PathVariable("accountId") UUID accountId) {
        Account response = accountService.getById(accountId);
        return ResponseEntity.status(HttpStatus.OK).body(AccountBalanceResponse.from(response));
    }
}

