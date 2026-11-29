package com.onestopbank.treasury.domain;
import java.math.*; import java.util.*;
/** Net open FX exposure by currency. Rate is base-currency major units per one source-currency major unit. */
public final class FxExposure {
 private FxExposure() {}
 public static Map<String,Long> netByCurrency(Map<String,Long> assets,Map<String,Long> liabilities){ Map<String,Long> out=new TreeMap<>(); if(assets!=null) assets.forEach((c,a)->{ CurrencyUnit.of(c); if(a==null||a<0) throw new IllegalArgumentException("Invalid asset amount"); out.merge(c,a,Math::addExact); }); if(liabilities!=null) liabilities.forEach((c,a)->{ CurrencyUnit.of(c); if(a==null||a<0) throw new IllegalArgumentException("Invalid liability amount"); out.merge(c,Math.negateExact(a),Math::addExact); }); return Map.copyOf(out); }
 public static long convertToBaseMinor(long sourceMinor,CurrencyUnit source,CurrencyUnit base,BigDecimal basePerSource){ if(basePerSource==null||basePerSource.signum()<=0) throw new IllegalArgumentException("A positive conversion rate is required"); BigDecimal major=BigDecimal.valueOf(sourceMinor).movePointLeft(source.exponent()); return major.multiply(basePerSource).movePointRight(base.exponent()).setScale(0,RoundingMode.HALF_EVEN).longValueExact(); }
}
