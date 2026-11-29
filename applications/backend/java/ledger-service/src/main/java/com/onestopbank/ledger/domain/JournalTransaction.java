package com.onestopbank.ledger.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "journal_transactions", uniqueConstraints = {
        @UniqueConstraint(name = "uk_journal_idempotency", columnNames = "idempotency_key")
})
public class JournalTransaction {
    @Id
    private UUID id;

    @Column(name = "idempotency_key", nullable = false, length = 120)
    private String idempotencyKey;

    @Column(name = "reference", nullable = false, length = 120)
    private String reference;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected JournalTransaction() {}

    public JournalTransaction(String idempotencyKey, String reference, String currency, long amountMinor) {
        this.id = UUID.randomUUID();
        this.idempotencyKey = idempotencyKey;
        this.reference = reference;
        this.currency = currency;
        this.amountMinor = amountMinor;
        this.status = "POSTED";
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getReference() { return reference; }
    public String getCurrency() { return currency; }
    public long getAmountMinor() { return amountMinor; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
