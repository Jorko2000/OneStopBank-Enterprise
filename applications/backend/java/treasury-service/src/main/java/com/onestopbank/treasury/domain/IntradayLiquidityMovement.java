package com.onestopbank.treasury.domain;

import java.time.Instant;
import java.util.UUID;

/** Immutable, idempotency-keyed movement in an intraday liquidity account. */
public record IntradayLiquidityMovement(UUID id, String accountId, String currency,
        long amountMinor, Direction direction, String sourceReference,
        String idempotencyKey, Instant occurredAt) {
    public enum Direction { CREDIT, DEBIT }
    public IntradayLiquidityMovement {
        if (id == null || occurredAt == null) throw new IllegalArgumentException("id and occurredAt are required");
        if (accountId == null || accountId.isBlank()) throw new IllegalArgumentException("accountId is required");
        CurrencyUnit.of(currency);
        if (amountMinor <= 0) throw new IllegalArgumentException("amountMinor must be positive");
        if (direction == null) throw new IllegalArgumentException("direction is required");
        if (sourceReference == null || sourceReference.isBlank()) throw new IllegalArgumentException("sourceReference is required");
        if (idempotencyKey == null || idempotencyKey.isBlank()) throw new IllegalArgumentException("idempotencyKey is required");
    }
    public long signedAmountMinor() { return direction == Direction.CREDIT ? amountMinor : Math.negateExact(amountMinor); }
}
