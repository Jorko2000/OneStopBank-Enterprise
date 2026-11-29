package com.onestopbank.treasury.domain;

import java.time.Instant;
import java.util.UUID;

/** Canonical internal payment instruction; external network identifiers are references only. */
public record PaymentInstruction(UUID id, String instructionReference, String debtorAccount,
        String creditorAccount, String debtorAgentBic, String creditorAgentBic,
        String currency, long amountMinor, String remittanceInformation,
        Instant requestedExecutionAt, Instant createdAt) {
    public PaymentInstruction {
        if (id == null || createdAt == null) throw new IllegalArgumentException("id and createdAt are required");
        require(instructionReference, "instructionReference"); require(debtorAccount, "debtorAccount");
        require(creditorAccount, "creditorAccount"); require(debtorAgentBic, "debtorAgentBic");
        require(creditorAgentBic, "creditorAgentBic");
        if (debtorAccount.equals(creditorAccount)) throw new IllegalArgumentException("debtor and creditor accounts must differ");
        CurrencyUnit.of(currency);
        if (amountMinor <= 0) throw new IllegalArgumentException("amountMinor must be positive");
        if (requestedExecutionAt == null) throw new IllegalArgumentException("requestedExecutionAt is required");
        if (remittanceInformation != null && remittanceInformation.length() > 140) throw new IllegalArgumentException("remittanceInformation exceeds 140 characters");
    }
    private static void require(String value, String field) { if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required"); }
}
