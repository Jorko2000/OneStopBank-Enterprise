package com.onestopbank.payment.acquiring;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ClearingReconciliation {
    public record ClearingRecord(String externalReference, long amountMinor, String currency) {
        public ClearingRecord {
            if (externalReference == null || externalReference.isBlank()) throw new IllegalArgumentException("externalReference required");
            if (amountMinor <= 0) throw new IllegalArgumentException("amountMinor must be positive");
            if (currency == null || !currency.matches("[A-Z]{3}")) throw new IllegalArgumentException("ISO currency required");
        }
    }
    public record Result(int accepted, int duplicate, int invalid, long acceptedAmountMinor) {}
    /** Validates and counts rows only; matching to internal payments is a separate controlled step. */
    public Result inspect(List<ClearingRecord> rows) {
        Set<String> seen = new HashSet<>(); int accepted = 0, duplicate = 0, invalid = 0; long total = 0;
        for (ClearingRecord row : rows) {
            if (row == null || row.externalReference() == null || row.externalReference().isBlank()
                    || row.amountMinor() <= 0 || row.currency() == null || !row.currency().matches("[A-Z]{3}")) { invalid++; continue; }
            if (!seen.add(row.externalReference())) { duplicate++; continue; }
            accepted++; total = Math.addExact(total, row.amountMinor());
        }
        return new Result(accepted, duplicate, invalid, total);
    }
}
