package com.onestopbank.treasury.domain;

import java.util.UUID;

/** Compares request fingerprints so a reused key cannot silently represent a different payment. */
public record ExecutionIdempotency(String key, String requestFingerprint, UUID executionId) {
    public ExecutionIdempotency {
        if (key == null || key.isBlank() || key.length() > 160 || requestFingerprint == null || requestFingerprint.isBlank() || executionId == null)
            throw new IllegalArgumentException("key, request fingerprint and execution ID are required");
    }
    public void assertSameRequest(String candidateFingerprint) {
        if (!requestFingerprint.equals(candidateFingerprint)) throw new IllegalStateException("idempotency key was already used for a different request");
    }
}
