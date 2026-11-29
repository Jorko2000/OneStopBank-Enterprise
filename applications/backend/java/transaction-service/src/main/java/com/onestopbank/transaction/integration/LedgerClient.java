package com.onestopbank.transaction.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.util.UUID;

@Component
public class LedgerClient {
    private final RestClient client;

    public LedgerClient(RestClient.Builder builder,
                        @Value("${services.ledger.url:http://localhost:8083}") String baseUrl) {
        this.client = builder.baseUrl(baseUrl).build();
    }

    public AccountResult getAccount(UUID accountId, String bearerToken) {
        return client.get().uri("/api/v1/accounts/{id}", accountId)
                .header("Authorization", "Bearer " + bearerToken)
                .retrieve().body(AccountResult.class);
    }

    public LedgerResult postTransfer(String idempotencyKey, LedgerTransfer request, String bearerToken) {
        return client.post().uri("/api/v1/transfers")
                .header("Idempotency-Key", idempotencyKey)
                .header("Authorization", "Bearer " + bearerToken)
                .body(request).retrieve().body(LedgerResult.class);
    }

    public record AccountResult(UUID accountId, String customerId, String currency,
                                 long balanceMinor, String status) {}
    public record LedgerTransfer(UUID sourceAccountId, UUID destinationAccountId,
                                 long amountMinor, String currency, String reference) {}
    public record LedgerResult(UUID transactionId, String status, String reference,
                               String currency, long amountMinor,
                               java.time.Instant createdAt, java.util.List<Object> entries,
                               boolean replayed) {}
}
