package com.onestopbank.payment.acquiring;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Merchant onboarding aggregate. Sensitive KYB evidence is referenced, never embedded. */
public final class MerchantProfile {
    public enum Status { PENDING_KYB, UNDER_REVIEW, ACTIVE, SUSPENDED, REJECTED }
    private final UUID id;
    private final String legalName;
    private final String registrationCountry;
    private final String registrationNumber;
    private final String kybEvidenceReference;
    private Status status;
    private Instant updatedAt;

    public MerchantProfile(UUID id, String legalName, String registrationCountry,
                           String registrationNumber, String kybEvidenceReference) {
        this.id = Objects.requireNonNull(id);
        this.legalName = requireText(legalName, "legalName");
        this.registrationCountry = requireCountry(registrationCountry);
        this.registrationNumber = requireText(registrationNumber, "registrationNumber");
        this.kybEvidenceReference = requireText(kybEvidenceReference, "kybEvidenceReference");
        this.status = Status.PENDING_KYB;
        this.updatedAt = Instant.now();
    }

    public void submitForReview() {
        requireStatus(Status.PENDING_KYB);
        status = Status.UNDER_REVIEW; updatedAt = Instant.now();
    }
    public void approve() {
        requireStatus(Status.UNDER_REVIEW);
        status = Status.ACTIVE; updatedAt = Instant.now();
    }
    public void reject() {
        requireStatus(Status.UNDER_REVIEW);
        status = Status.REJECTED; updatedAt = Instant.now();
    }
    public void suspend() {
        requireStatus(Status.ACTIVE);
        status = Status.SUSPENDED; updatedAt = Instant.now();
    }
    public void reactivate() {
        requireStatus(Status.SUSPENDED);
        status = Status.ACTIVE; updatedAt = Instant.now();
    }
    private void requireStatus(Status expected) {
        if (status != expected) throw new IllegalStateException("Expected merchant status " + expected + " but was " + status);
    }
    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        return value.trim();
    }
    private static String requireCountry(String value) {
        String country = requireText(value, "registrationCountry").toUpperCase();
        if (!country.matches("[A-Z]{2}")) throw new IllegalArgumentException("registrationCountry must be ISO alpha-2");
        return country;
    }
    public UUID id() { return id; }
    public String legalName() { return legalName; }
    public String registrationCountry() { return registrationCountry; }
    public String registrationNumber() { return registrationNumber; }
    public String kybEvidenceReference() { return kybEvidenceReference; }
    public Status status() { return status; }
    public Instant updatedAt() { return updatedAt; }
}
