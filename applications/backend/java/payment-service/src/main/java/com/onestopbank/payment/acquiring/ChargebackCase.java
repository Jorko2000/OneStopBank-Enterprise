package com.onestopbank.payment.acquiring;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class ChargebackCase {
    public enum Status { RECEIVED, UNDER_REVIEW, REPRESENTED, ACCEPTED, WON, LOST, CLOSED }
    private final UUID id;
    private final UUID paymentId;
    private final long disputedAmountMinor;
    private final String currency;
    private final String reasonCode;
    private Status status = Status.RECEIVED;
    private Instant updatedAt = Instant.now();
    public ChargebackCase(UUID id, UUID paymentId, long amountMinor, String currency, String reasonCode) {
        this.id = Objects.requireNonNull(id); this.paymentId = Objects.requireNonNull(paymentId);
        if (amountMinor <= 0) throw new IllegalArgumentException("Disputed amount must be positive");
        if (currency == null || !currency.matches("[A-Z]{3}")) throw new IllegalArgumentException("ISO currency required");
        if (reasonCode == null || reasonCode.isBlank()) throw new IllegalArgumentException("Reason code required");
        this.disputedAmountMinor = amountMinor; this.currency = currency; this.reasonCode = reasonCode;
    }
    public void beginReview() { transition(Status.RECEIVED, Status.UNDER_REVIEW); }
    public void submitRepresentment() { transition(Status.UNDER_REVIEW, Status.REPRESENTED); }
    public void accept() { transition(Status.UNDER_REVIEW, Status.ACCEPTED); }
    public void decideWon() { transition(Status.REPRESENTED, Status.WON); }
    public void decideLost() { transition(Status.REPRESENTED, Status.LOST); }
    public void close() {
        if (status != Status.ACCEPTED && status != Status.WON && status != Status.LOST)
            throw new IllegalStateException("Only resolved chargebacks can be closed");
        status = Status.CLOSED; updatedAt = Instant.now();
    }
    private void transition(Status expected, Status next) {
        if (status != expected) throw new IllegalStateException("Expected " + expected + " but was " + status);
        status = next; updatedAt = Instant.now();
    }
    public UUID id() { return id; }
    public UUID paymentId() { return paymentId; }
    public long disputedAmountMinor() { return disputedAmountMinor; }
    public String currency() { return currency; }
    public String reasonCode() { return reasonCode; }
    public Status status() { return status; }
    public Instant updatedAt() { return updatedAt; }
}
