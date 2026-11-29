package com.onestopbank.treasury.domain;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class IntradayAndRegulatoryMetricsTest {
    @Test void movementHasSignedDirectionAndRequiresIdempotencyKey() {
        var debit = new IntradayLiquidityMovement(UUID.randomUUID(), "NOSTRO-1", "EUR", 125,
                IntradayLiquidityMovement.Direction.DEBIT, "PAY-123", "idem-123", Instant.EPOCH);
        assertEquals(-125, debit.signedAmountMinor());
        assertThrows(IllegalArgumentException.class, () -> new IntradayLiquidityMovement(UUID.randomUUID(), "A", "EUR", 1,
                IntradayLiquidityMovement.Direction.CREDIT, "REF", " ", Instant.EPOCH));
    }
    @Test void thresholdDetectsBreachAndShortfall() {
        var threshold = new LiquidityThreshold("A", "EUR", 500);
        assertTrue(threshold.breached(450));
        assertEquals(50, threshold.shortfallMinor(450));
        assertFalse(threshold.breached(500));
    }
    @Test void stressAppliesHaircutAndAdditionalOutflow() {
        var result = new LiquidityStressScenario("severe", 1_000, 2_000, 50).apply(10_000, 5_000);
        assertEquals(9_000, result.stressedHqlaMinor());
        assertEquals(6_050, result.stressedNetOutflowMinor());
        assertEquals(2_950, result.netLiquidityMinor());
    }
    @Test void lcrStyleRatioIsCalculatedInBasisPoints() {
        var metric = new LiquidityCoverage(120_000, 100_000);
        assertEquals(12_000, metric.ratioBasisPoints());
        assertFalse(metric.belowThreshold(10_000));
    }
    @Test void nsfrStyleRatioFlagsInsufficientStableFunding() {
        var metric = new NetStableFunding(80_000, 100_000);
        assertEquals(8_000, metric.ratioBasisPoints());
        assertTrue(metric.belowThreshold(10_000));
    }
    @Test void zeroDenominatorDoesNotDivideByZero() {
        assertEquals(Long.MAX_VALUE, new LiquidityCoverage(1, 0).ratioBasisPoints());
        assertEquals(0, new NetStableFunding(0, 0).ratioBasisPoints());
    }
}
