package com.onestopbank.treasury.domain;

/** NSFR-style ratio from externally policy-weighted ASF and RSF amounts. */
public record NetStableFunding(long availableStableFundingMinor, long requiredStableFundingMinor) {
    public NetStableFunding {
        if (availableStableFundingMinor < 0 || requiredStableFundingMinor < 0) throw new IllegalArgumentException("Funding amounts cannot be negative");
    }
    public long ratioBasisPoints() {
        if (requiredStableFundingMinor == 0) return availableStableFundingMinor == 0 ? 0 : Long.MAX_VALUE;
        return java.math.BigDecimal.valueOf(availableStableFundingMinor).multiply(java.math.BigDecimal.valueOf(10_000))
                .divide(java.math.BigDecimal.valueOf(requiredStableFundingMinor), 0, java.math.RoundingMode.HALF_UP).longValueExact();
    }
    public boolean belowThreshold(int minimumBasisPoints) {
        if (minimumBasisPoints < 0) throw new IllegalArgumentException("minimumBasisPoints cannot be negative");
        return ratioBasisPoints() < minimumBasisPoints;
    }
}
