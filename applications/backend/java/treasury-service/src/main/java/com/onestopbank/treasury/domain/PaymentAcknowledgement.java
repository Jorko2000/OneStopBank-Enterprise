package com.onestopbank.treasury.domain;

import java.time.Instant;
import java.util.UUID;

/** Normalized network response; raw external payloads should be stored encrypted and access-controlled. */
public record PaymentAcknowledgement(UUID id, UUID messageId, String networkReference,
        Outcome outcome, String reasonCode, Instant receivedAt) {
    public enum Outcome { ACCEPTED, REJECTED, PENDING }
    public PaymentAcknowledgement {
        if (id == null || messageId == null || receivedAt == null || outcome == null) throw new IllegalArgumentException("identity, outcome and timestamp are required");
        if (networkReference == null || networkReference.isBlank()) throw new IllegalArgumentException("networkReference is required");
        if (outcome == Outcome.REJECTED && (reasonCode == null || reasonCode.isBlank())) throw new IllegalArgumentException("rejection reasonCode is required");
    }
}
