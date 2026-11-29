package com.onestopbank.treasury.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Configurable what-if scenario, not a regulatory-prescribed stress test. */
public record LiquidityStressScenario(String name, int hqlaHaircutBasisPoints,
        int additionalOutflowBasisPoints, long additionalOutflowMinor) {
    public LiquidityStressScenario {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("scenario name is required");
        if (hqlaHaircutBasisPoints < 0 || hqlaHaircutBasisPoints > 10_000 || additionalOutflowBasisPoints < 0 || additionalOutflowBasisPoints > 100_000 || additionalOutflowMinor < 0)
            throw new IllegalArgumentException("Invalid stress parameters");
    }
    public Result apply(long hqlaMinor, long baselineNetOutflowMinor) {
        if (hqlaMinor < 0 || baselineNetOutflowMinor < 0) throw new IllegalArgumentException("Balances cannot be negative");
        long stressedHqla = BigDecimal.valueOf(hqlaMinor).multiply(BigDecimal.valueOf(10_000L-hqlaHaircutBasisPoints)).divide(BigDecimal.valueOf(10_000), 0, RoundingMode.DOWN).longValueExact();
        long stressedOutflow = BigDecimal.valueOf(baselineNetOutflowMinor).multiply(BigDecimal.valueOf(10_000L+additionalOutflowBasisPoints)).divide(BigDecimal.valueOf(10_000), 0, RoundingMode.UP).longValueExact();
        stressedOutflow = Math.addExact(stressedOutflow, additionalOutflowMinor);
        return new Result(stressedHqla, stressedOutflow, Math.subtractExact(stressedHqla, stressedOutflow));
    }
    public record Result(long stressedHqlaMinor, long stressedNetOutflowMinor, long netLiquidityMinor) {}
}
