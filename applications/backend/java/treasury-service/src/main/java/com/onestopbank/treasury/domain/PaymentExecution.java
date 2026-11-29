package com.onestopbank.treasury.domain;

import java.time.Instant;
import java.util.UUID;

/** Immutable execution aggregate snapshot. Each transition should be persisted with optimistic locking. */
public record PaymentExecution(UUID executionId, UUID instructionId, String idempotencyKey,
        ExecutionState state, int version, Instant createdAt, Instant updatedAt, String failureCode) {
    public PaymentExecution {
        if (executionId == null || instructionId == null || createdAt == null || updatedAt == null || state == null)
            throw new IllegalArgumentException("execution identity, state and timestamps are required");
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 160)
            throw new IllegalArgumentException("idempotencyKey is required and limited to 160 characters");
        if (version < 0 || updatedAt.isBefore(createdAt)) throw new IllegalArgumentException("invalid version or timestamps");
        if (state == ExecutionState.FAILED && (failureCode == null || failureCode.isBlank()))
            throw new IllegalArgumentException("failed execution requires failureCode");
    }
    public PaymentExecution transition(ExecutionState next, Instant at, String failure) {
        state.transitionTo(next);
        if (at == null || at.isBefore(updatedAt)) throw new IllegalArgumentException("transition timestamp cannot move backwards");
        return new PaymentExecution(executionId, instructionId, idempotencyKey, next, version + 1,
                createdAt, at, next == ExecutionState.FAILED ? failure : null);
    }
}
