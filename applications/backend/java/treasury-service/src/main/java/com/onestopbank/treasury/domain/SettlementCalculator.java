package com.onestopbank.treasury.domain;

/** Merchant settlement is calculated in one currency; FX must be a separate quoted operation. */
public final class SettlementCalculator {
    private SettlementCalculator() {}
    public record Result(long capturedMinor,long refundedMinor,long feeMinor,long netPayableMinor) {}
    public static Result calculate(long captured,long refunded,long feeBasisPoints,long fixedFeeMinor) {
        if(captured<0 || refunded<0 || refunded>captured) throw new IllegalArgumentException("Invalid captured/refunded totals");
        if(feeBasisPoints<0 || feeBasisPoints>10_000 || fixedFeeMinor<0) throw new IllegalArgumentException("Invalid fee configuration");
        long fee=Math.addExact(Math.multiplyExact(captured,feeBasisPoints)/10_000,fixedFeeMinor);
        long net=Math.subtractExact(Math.subtractExact(captured,refunded),fee);
        if(net<0) throw new IllegalStateException("Settlement deductions exceed captured funds");
        return new Result(captured,refunded,fee,net);
    }
}
