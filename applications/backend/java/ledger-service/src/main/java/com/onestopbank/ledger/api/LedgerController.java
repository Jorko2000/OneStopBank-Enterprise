package com.onestopbank.ledger.api;

import com.onestopbank.ledger.api.ApiModels.*;
import com.onestopbank.ledger.application.LedgerApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import java.util.List;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import com.onestopbank.ledger.api.HistoryModels.TransactionHistoryItem;

@RestController
@RequestMapping("/api/v1")
public class LedgerController {
    private final LedgerApplicationService service;

    public LedgerController(LedgerApplicationService service) {
        this.service = service;
    }

    @PostMapping("/accounts")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createAccount(@Valid @RequestBody CreateAccountRequest request) {
        return service.createAccount(request);
    }

    @GetMapping("/accounts/me")
    public List<AccountResponse> getMyAccounts(JwtAuthenticationToken authentication) {
        return service.getAccountsForCustomer(authentication.getToken().getSubject());
    }

    @GetMapping("/accounts/{accountId}")
    public AccountResponse getAccount(@PathVariable UUID accountId,
                                      JwtAuthenticationToken authentication) {
        AccountResponse account = service.getAccount(accountId);
        if (!account.customerId().equals(authentication.getToken().getSubject())) {
            throw new AccessDeniedException("Account does not belong to the authenticated customer");
        }
        return account;
    }

    @PostMapping("/transfers")
    @ResponseStatus(HttpStatus.CREATED)
    public TransferResponse transfer(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody TransferRequest request,
            JwtAuthenticationToken authentication) {
        AccountResponse source = service.getAccount(request.sourceAccountId());
        boolean operator = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_BANK_OPERATOR")
                        || a.getAuthority().equals("ROLE_ADMINISTRATOR"));
        if (!source.customerId().equals(authentication.getToken().getSubject()) && !operator) {
            throw new AccessDeniedException("Source account does not belong to the authenticated customer");
        }
        return service.transfer(idempotencyKey, request);
    }

    @GetMapping("/accounts/{accountId}/transactions")
    public Page<TransactionHistoryItem> getTransactionHistory(
            @PathVariable UUID accountId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            JwtAuthenticationToken authentication) {
        AccountResponse account = service.getAccount(accountId);
        if (!account.customerId().equals(authentication.getToken().getSubject())) {
            throw new AccessDeniedException("Account does not belong to the authenticated customer");
        }
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        return service.getTransactionHistory(accountId,
                PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt")));
    }
}
