package com.onestopbank.treasury.domain;

import java.util.Map;
import java.util.Set;

/** ISO-4217 currency metadata; amounts are always stored as integer minor units. */
public record CurrencyUnit(String code, int exponent) {
    private static final Map<String,Integer> EXPONENTS = Map.ofEntries(
        Map.entry("EUR",2), Map.entry("USD",2), Map.entry("GBP",2), Map.entry("BGN",2),
        Map.entry("CHF",2), Map.entry("JPY",0), Map.entry("KRW",0), Map.entry("KWD",3),
        Map.entry("BHD",3), Map.entry("CLF",4));
    public CurrencyUnit {
        if (code == null || !code.matches("[A-Z]{3}")) throw new IllegalArgumentException("Currency must be an uppercase ISO code");
        Integer expected = EXPONENTS.get(code);
        if (expected == null || exponent != expected) throw new IllegalArgumentException("Unsupported currency or exponent mismatch: " + code);
    }
    public static CurrencyUnit of(String code) {
        if (code == null) throw new IllegalArgumentException("Currency is required");
        String normalized=code.toUpperCase(java.util.Locale.ROOT);
        Integer exponent=EXPONENTS.get(normalized);
        if(exponent==null) throw new IllegalArgumentException("Unsupported currency: "+normalized);
        return new CurrencyUnit(normalized,exponent);
    }
    public long toMinor(java.math.BigDecimal major) {
        if (major == null || major.signum() < 0) throw new IllegalArgumentException("Amount must be non-negative");
        return major.movePointRight(exponent).setScale(0, java.math.RoundingMode.UNNECESSARY).longValueExact();
    }
}
