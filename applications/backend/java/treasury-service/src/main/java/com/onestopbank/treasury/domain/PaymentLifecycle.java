package com.onestopbank.treasury.domain;

import java.util.EnumMap;
import java.util.Map;

/** Enforces legal payment state transitions; callers persist each transition as an audit event. */
public final class PaymentLifecycle {
    private static final Map<PaymentMessage.MessageStatus, java.util.Set<PaymentMessage.MessageStatus>> NEXT = new EnumMap<>(PaymentMessage.MessageStatus.class);
    static {
        NEXT.put(PaymentMessage.MessageStatus.DRAFT, java.util.Set.of(PaymentMessage.MessageStatus.VALIDATED, PaymentMessage.MessageStatus.REJECTED));
        NEXT.put(PaymentMessage.MessageStatus.VALIDATED, java.util.Set.of(PaymentMessage.MessageStatus.QUEUED, PaymentMessage.MessageStatus.REJECTED));
        NEXT.put(PaymentMessage.MessageStatus.QUEUED, java.util.Set.of(PaymentMessage.MessageStatus.SENT, PaymentMessage.MessageStatus.FAILED));
        NEXT.put(PaymentMessage.MessageStatus.SENT, java.util.Set.of(PaymentMessage.MessageStatus.ACKNOWLEDGED, PaymentMessage.MessageStatus.REJECTED, PaymentMessage.MessageStatus.FAILED));
    }
    private PaymentLifecycle() {}
    public static PaymentMessage.MessageStatus transition(PaymentMessage.MessageStatus current, PaymentMessage.MessageStatus next) {
        if (current == null || next == null || !NEXT.getOrDefault(current, java.util.Set.of()).contains(next))
            throw new IllegalStateException("illegal payment transition: " + current + " -> " + next);
        return next;
    }
}
