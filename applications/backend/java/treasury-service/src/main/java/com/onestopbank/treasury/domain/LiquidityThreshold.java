package com.onestopbank.treasury.domain;

/** Currency-specific operational threshold; amounts use currency minor units. */
public record LiquidityThreshold(String accountId, String currency, long minimumAvailableMinor) {
    public LiquidityThreshold {
        if (accountId == null || accountId.isBlank()) throw new IllegalArgumentException("accountId is required");
        CurrencyUnit.of(currency);
        if (minimumAvailableMinor < 0) throw new IllegalArgumentException("minimum threshold cannot be negative");
    }
    public boolean breached(long availableMinor) { return availableMinor < minimumAvailableMinor; }
    public long shortfallMinor(long availableMinor) { return Math.max(0, Math.subtractExact(minimumAvailableMinor, availableMinor)); }
}
