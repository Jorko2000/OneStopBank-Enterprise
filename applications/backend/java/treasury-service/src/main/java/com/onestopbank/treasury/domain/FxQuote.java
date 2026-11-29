package com.onestopbank.treasury.domain;

import java.math.*;
import java.time.Instant;
import java.util.UUID;

/** Rate means quote-currency major units for one base-currency major unit. */
public record FxQuote(UUID id, String baseCurrency, String quoteCurrency, BigDecimal rate,
                      Instant createdAt, Instant expiresAt, String provider, String status) {
    public FxQuote {
        if(id==null) id=UUID.randomUUID();
        CurrencyUnit.of(baseCurrency); CurrencyUnit.of(quoteCurrency);
        if(baseCurrency.equals(quoteCurrency)) throw new IllegalArgumentException("FX currencies must differ");
        if(rate==null || rate.signum()<=0 || rate.scale()>12) throw new IllegalArgumentException("Invalid FX rate");
        if(createdAt==null || expiresAt==null || !expiresAt.isAfter(createdAt)) throw new IllegalArgumentException("Invalid quote validity");
        if(provider==null || provider.isBlank()) throw new IllegalArgumentException("Rate provider is required");
        if(status==null || !status.equals("FIRM")) throw new IllegalArgumentException("Only firm quotes can be executed");
    }
    public long convert(long baseMinor, Instant executionTime) {
        if(baseMinor<=0) throw new IllegalArgumentException("Amount must be positive");
        if(executionTime==null || executionTime.isBefore(createdAt) || !executionTime.isBefore(expiresAt))
            throw new IllegalStateException("FX quote is not valid at execution time");
        CurrencyUnit base=CurrencyUnit.of(baseCurrency), quote=CurrencyUnit.of(quoteCurrency);
        BigDecimal baseMajor=BigDecimal.valueOf(baseMinor,base.exponent());
        BigDecimal quoteMajor=baseMajor.multiply(rate);
        return quoteMajor.movePointRight(quote.exponent()).setScale(0,RoundingMode.HALF_EVEN).longValueExact();
    }
}
