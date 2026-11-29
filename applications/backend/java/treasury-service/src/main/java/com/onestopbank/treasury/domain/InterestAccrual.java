package com.onestopbank.treasury.domain;

import java.math.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** ACT/365 simple daily accrual; posting cadence is deliberately separate from calculation. */
public final class InterestAccrual {
    private InterestAccrual() {}
    public static long calculateMinor(long principalMinor, BigDecimal annualRate,
                                      LocalDate fromInclusive, LocalDate toExclusive,
                                      CurrencyUnit currency) {
        if(principalMinor<0) throw new IllegalArgumentException("Principal cannot be negative");
        if(annualRate==null || annualRate.signum()<0 || annualRate.compareTo(BigDecimal.ONE)>0)
            throw new IllegalArgumentException("Annual rate must be between 0 and 1");
        if(fromInclusive==null || toExclusive==null || !toExclusive.isAfter(fromInclusive))
            throw new IllegalArgumentException("Accrual period must be non-empty");
        if(currency==null) throw new IllegalArgumentException("Currency is required");
        long days=ChronoUnit.DAYS.between(fromInclusive,toExclusive);
        return BigDecimal.valueOf(principalMinor).multiply(annualRate)
            .multiply(BigDecimal.valueOf(days)).divide(BigDecimal.valueOf(365),0,RoundingMode.HALF_EVEN).longValueExact();
    }
}
