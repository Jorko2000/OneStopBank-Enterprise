package com.onestopbank.ledger.api;

import java.time.Instant;
import java.util.UUID;

public final class HistoryModels {
    private HistoryModels() {}
    public record TransactionHistoryItem(
            UUID transactionId, String reference, String direction,
            long amountMinor, String currency, String status, Instant createdAt,
            UUID counterpartyAccountId) {}
}
