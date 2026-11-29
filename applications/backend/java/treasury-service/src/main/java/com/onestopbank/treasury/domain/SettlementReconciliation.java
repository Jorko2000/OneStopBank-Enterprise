package com.onestopbank.treasury.domain;

import java.time.Instant;
import java.util.UUID;

/** Compares expected instruction value with externally reported settlement value. */
public record SettlementReconciliation(UUID id, UUID instructionId, String statementReference,
        long expectedAmountMinor, long settledAmountMinor, String currency,
        Status status, Instant reconciledAt) {
    public enum Status { MATCHED, AMOUNT_MISMATCH, MISSING_SETTLEMENT, DUPLICATE_REFERENCE }
    public SettlementReconciliation {
        if (id == null || instructionId == null || reconciledAt == null || status == null) throw new IllegalArgumentException("identity, status and timestamp are required");
        if (statementReference == null || statementReference.isBlank()) throw new IllegalArgumentException("statementReference is required");
        CurrencyUnit.of(currency);
        if (expectedAmountMinor <= 0 || settledAmountMinor < 0) throw new IllegalArgumentException("invalid settlement amounts");
    }
    public static Status determine(long expected, long actual, boolean duplicate) {
        if (duplicate) return Status.DUPLICATE_REFERENCE;
        if (actual == 0) return Status.MISSING_SETTLEMENT;
        return expected == actual ? Status.MATCHED : Status.AMOUNT_MISMATCH;
    }
}
