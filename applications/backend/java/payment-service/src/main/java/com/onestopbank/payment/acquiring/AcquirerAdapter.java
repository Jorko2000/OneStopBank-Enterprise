package com.onestopbank.payment.acquiring;

import java.util.UUID;

/** Provider-neutral boundary. Implementations must never receive PAN/CVV/PIN data. */
public interface AcquirerAdapter {
    record AuthorizationCommand(UUID paymentId, String merchantId, long amountMinor,
                                String currency, String networkTokenReference, String idempotencyKey) {}
    record AuthorizationResult(String provider, String providerReference, Decision decision,
                               String reasonCode) {
        public enum Decision { APPROVED, DECLINED, ERROR }
    }
    String providerCode();
    AuthorizationResult authorize(AuthorizationCommand command);
    AuthorizationResult reverse(String providerReference, String idempotencyKey);
}
