package com.onestopbank.treasury.domain;

/** Configurable LCR-style arithmetic. Factors/eligibility must be supplied by policy owners. */
public record LiquidityCoverage(long eligibleHqlaMinor, long netCashOutflows30dMinor) {
    public LiquidityCoverage {
        if (eligibleHqlaMinor < 0 || netCashOutflows30dMinor < 0) throw new IllegalArgumentException("Amounts cannot be negative");
    }
    public long ratioBasisPoints() {
        if (netCashOutflows30dMinor == 0) return eligibleHqlaMinor == 0 ? 0 : Long.MAX_VALUE;
        return java.math.BigDecimal.valueOf(eligibleHqlaMinor).multiply(java.math.BigDecimal.valueOf(10_000))
                .divide(java.math.BigDecimal.valueOf(netCashOutflows30dMinor), 0, java.math.RoundingMode.HALF_UP).longValueExact();
    }
    public boolean belowThreshold(int minimumBasisPoints) {
        if (minimumBasisPoints < 0) throw new IllegalArgumentException("minimumBasisPoints cannot be negative");
        return ratioBasisPoints() < minimumBasisPoints;
    }
}
