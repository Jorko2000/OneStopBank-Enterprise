package com.onestopbank.ledger.api;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ApiModels {
    private ApiModels() {}

    public record CreateAccountRequest(
            @NotBlank @Size(max = 100) String customerId,
            @Pattern(regexp = "^[A-Za-z]{3}$") String currency) {}

    public record AccountResponse(
            UUID accountId, String customerId, String currency,
            long balanceMinor, String status) {}

    public record TransferRequest(
            @NotNull UUID sourceAccountId,
            @NotNull UUID destinationAccountId,
            @Positive long amountMinor,
            @Pattern(regexp = "^[A-Za-z]{3}$") String currency,
            @Size(max = 120) String reference) {}

    public record JournalLineResponse(
            UUID accountId, String direction, long amountMinor, String currency) {}

    public record TransferResponse(
            UUID transactionId, String status, String reference, String currency,
            long amountMinor, Instant createdAt, List<JournalLineResponse> entries,
            boolean replayed) {}
}
