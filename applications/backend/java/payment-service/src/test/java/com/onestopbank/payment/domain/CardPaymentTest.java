package com.onestopbank.payment.domain;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class CardPaymentTest {
    private CardPayment payment() {
        return new CardPayment(UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),"customer-1","merchant-1","idem-1",10000,"EUR");
    }
    @Test void capturesAndAllowsPartialThenFullRefund() {
        CardPayment p=payment(); p.capture(8000);
        p.refund(3000); assertEquals("PARTIALLY_REFUNDED",p.getStatus());
        p.refund(5000); assertEquals("REFUNDED",p.getStatus());
        assertEquals(8000,p.getRefundedMinor());
    }
    @Test void cannotRefundMoreThanCaptured() {
        CardPayment p=payment(); p.capture(5000);
        assertThrows(IllegalArgumentException.class,()->p.refund(5001));
    }
    @Test void authorizationCanBeReversedOnlyBeforeCapture() {
        CardPayment p=payment(); p.reverse(); assertEquals("REVERSED",p.getStatus());
        assertThrows(IllegalStateException.class,()->p.capture(1000));
    }
}
