package com.onestopbank.payment.acquiring;

/** Amounts are integer minor units; basis points are 1/100th of one percent. */
public record MerchantPricing(String merchantId, String currency, int feeBasisPoints,
                              long fixedFeeMinor, long minimumFeeMinor, long maximumFeeMinor) {
    public MerchantPricing {
        if (merchantId == null || merchantId.isBlank()) throw new IllegalArgumentException("merchantId required");
        if (currency == null || !currency.matches("[A-Z]{3}")) throw new IllegalArgumentException("ISO currency required");
        if (feeBasisPoints < 0 || feeBasisPoints > 10_000) throw new IllegalArgumentException("feeBasisPoints out of range");
        if (fixedFeeMinor < 0 || minimumFeeMinor < 0 || maximumFeeMinor < minimumFeeMinor)
            throw new IllegalArgumentException("Invalid fee bounds");
    }
    public long calculateFee(long transactionAmountMinor) {
        if (transactionAmountMinor <= 0) throw new IllegalArgumentException("Transaction amount must be positive");
        long numerator = Math.addExact(Math.multiplyExact(transactionAmountMinor, feeBasisPoints), 5_000L);
        long variable = Math.floorDiv(numerator, 10_000L);
        long raw = Math.addExact(variable, fixedFeeMinor);
        return Math.min(maximumFeeMinor, Math.max(minimumFeeMinor, raw));
    }
    public long calculateNetPayout(long capturedMinor, long refundedMinor) {
        if (capturedMinor < 0 || refundedMinor < 0 || refundedMinor > capturedMinor)
            throw new IllegalArgumentException("Invalid captured/refunded amounts");
        long gross = capturedMinor - refundedMinor;
        if (gross == 0) return 0;
        return Math.max(0, gross - calculateFee(gross));
    }
}
