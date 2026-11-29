package com.onestopbank.payment.acquiring;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class AcquiringDomainTest {
    @Test void merchantMustPassKybBeforeActivation() {
        MerchantProfile merchant = new MerchantProfile(UUID.randomUUID(), "Example Ltd", "bg", "BG-123", "vault://kyb/123");
        assertThrows(IllegalStateException.class, merchant::approve);
        merchant.submitForReview(); merchant.approve();
        assertEquals(MerchantProfile.Status.ACTIVE, merchant.status());
        merchant.suspend(); merchant.reactivate();
        assertEquals(MerchantProfile.Status.ACTIVE, merchant.status());
    }
    @Test void pricingUsesMinorUnitsAndConfiguredBounds() {
        MerchantPricing pricing = new MerchantPricing("m-1", "EUR", 150, 10, 20, 5000);
        assertEquals(160, pricing.calculateFee(10_000));
        assertEquals(9_840, pricing.calculateNetPayout(10_000, 0));
        assertEquals(0, pricing.calculateNetPayout(10_000, 10_000));
        assertThrows(IllegalArgumentException.class, () -> pricing.calculateFee(0));
    }
    @Test void chargebackRequiresLegalStateTransitions() {
        ChargebackCase c = new ChargebackCase(UUID.randomUUID(), UUID.randomUUID(), 1200, "EUR", "FRAUD");
        assertThrows(IllegalStateException.class, c::decideWon);
        c.beginReview(); c.submitRepresentment(); c.decideWon(); c.close();
        assertEquals(ChargebackCase.Status.CLOSED, c.status());
    }
    @Test void clearingInspectionCountsDuplicatesAndTotals() {
        ClearingReconciliation r = new ClearingReconciliation();
        var result = r.inspect(List.of(new ClearingReconciliation.ClearingRecord("ref-1", 100, "EUR"),
            new ClearingReconciliation.ClearingRecord("ref-1", 100, "EUR"),
            new ClearingReconciliation.ClearingRecord("ref-2", 200, "EUR")));
        assertEquals(2, result.accepted()); assertEquals(1, result.duplicate());
        assertEquals(300, result.acceptedAmountMinor());
    }
    @Test void acquirerRouterOnlyReturnsAllowlistedProvider() {
        AcquirerAdapter adapter = new AcquirerAdapter() {
            public String providerCode() { return "SIMULATOR"; }
            public AuthorizationResult authorize(AuthorizationCommand c) { return null; }
            public AuthorizationResult reverse(String r, String k) { return null; }
        };
        AcquirerRouter router = new AcquirerRouter(List.of(adapter));
        assertSame(adapter, router.route("SIMULATOR"));
        assertThrows(IllegalArgumentException.class, () -> router.route("UNKNOWN"));
    }
}
