package com.onestopbank.treasury.domain;
/** Credit exposure limit for one legal counterparty and currency. */
public record CounterpartyLimit(String counterpartyId,String currency,long limitMinor,long currentExposureMinor) {
 public CounterpartyLimit { if(counterpartyId==null||counterpartyId.isBlank()) throw new IllegalArgumentException("counterpartyId is required"); CurrencyUnit.of(currency); if(limitMinor<=0||currentExposureMinor<0) throw new IllegalArgumentException("Invalid limit or exposure"); }
 public long availableLimitMinor(){ return Math.max(0,limitMinor-currentExposureMinor); }
 public boolean canAdd(long proposed){ if(proposed<0) throw new IllegalArgumentException("Proposed exposure cannot be negative"); return proposed<=availableLimitMinor(); }
 public long utilizationBasisPoints(){ return java.math.BigDecimal.valueOf(currentExposureMinor).multiply(java.math.BigDecimal.valueOf(10000)).divide(java.math.BigDecimal.valueOf(limitMinor),0,java.math.RoundingMode.HALF_UP).longValueExact(); }
}
