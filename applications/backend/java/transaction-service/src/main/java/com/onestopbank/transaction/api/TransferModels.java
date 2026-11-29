package com.onestopbank.transaction.api;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.UUID;

public final class TransferModels {
    private TransferModels() {}

    public record CreateTransferRequest(
            @NotNull UUID sourceAccountId,
            @NotNull UUID destinationAccountId,
            @Positive long amountMinor,
            @Pattern(regexp = "^[A-Za-z]{3}$") String currency,
            @Size(max = 120) String reference,
            @Size(max = 128) String deviceId) {}

    public record TransferResponse(
            UUID transactionId,
            String status,
            String riskDecision,
            Integer riskScore,
            UUID ledgerTransactionId,
            String failureReason,
            Instant createdAt,
            Instant updatedAt,
            boolean replayed) {}
}
