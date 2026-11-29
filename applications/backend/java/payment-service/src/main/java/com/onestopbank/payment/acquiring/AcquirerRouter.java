package com.onestopbank.payment.acquiring;

import java.util.List;

/** Deterministic allowlisted routing; no automatic retry after an ambiguous authorization result. */
public final class AcquirerRouter {
    private final List<AcquirerAdapter> adapters;
    public AcquirerRouter(List<AcquirerAdapter> adapters) {
        if (adapters == null || adapters.isEmpty()) throw new IllegalArgumentException("At least one acquirer adapter is required");
        this.adapters = List.copyOf(adapters);
    }
    public AcquirerAdapter route(String providerCode) {
        return adapters.stream().filter(a -> a.providerCode().equals(providerCode)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Acquirer is not allowlisted: " + providerCode));
    }
}
