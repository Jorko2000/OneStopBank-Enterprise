package com.onestopbank.treasury.domain;

import java.time.Instant;

/** A forward action and its named compensation; actual handlers belong to application adapters. */
public record SagaStep(String name, String forwardCommand, String compensationCommand,
        Status status, Instant updatedAt, String failureCode) {
    public enum Status { PENDING, COMPLETED, COMPENSATION_PENDING, COMPENSATED, FAILED }
    public SagaStep {
        if (name == null || name.isBlank() || forwardCommand == null || forwardCommand.isBlank()
                || compensationCommand == null || compensationCommand.isBlank() || status == null || updatedAt == null)
            throw new IllegalArgumentException("saga step fields are required");
    }
    public SagaStep complete(Instant at) {
        if (status != Status.PENDING || at == null || at.isBefore(updatedAt)) throw new IllegalStateException("step cannot be completed from " + status);
        return new SagaStep(name, forwardCommand, compensationCommand, Status.COMPLETED, at, null);
    }
    public SagaStep requireCompensation(Instant at, String code) {
        if (status != Status.COMPLETED || at == null || at.isBefore(updatedAt)) throw new IllegalStateException("only completed steps can require compensation");
        return new SagaStep(name, forwardCommand, compensationCommand, Status.COMPENSATION_PENDING, at, code);
    }
    public SagaStep compensated(Instant at) {
        if (status != Status.COMPENSATION_PENDING || at == null || at.isBefore(updatedAt)) throw new IllegalStateException("compensation is not pending");
        return new SagaStep(name, forwardCommand, compensationCommand, Status.COMPENSATED, at, failureCode);
    }
}
