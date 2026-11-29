package com.onestopbank.ledger.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "journal_entries", indexes = {
        @Index(name = "idx_journal_entries_transaction", columnList = "journal_transaction_id"),
        @Index(name = "idx_journal_entries_account", columnList = "account_id")
})
public class JournalEntry {
    @Id
    private UUID id;

    @Column(name = "journal_transaction_id", nullable = false)
    private UUID journalTransactionId;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(nullable = false, length = 10)
    private String direction;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected JournalEntry() {}

    public JournalEntry(UUID transactionId, UUID accountId, String direction, long amountMinor, String currency) {
        this.id = UUID.randomUUID();
        this.journalTransactionId = transactionId;
        this.accountId = accountId;
        this.direction = direction;
        this.amountMinor = amountMinor;
        this.currency = currency;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getJournalTransactionId() { return journalTransactionId; }
    public UUID getAccountId() { return accountId; }
    public String getDirection() { return direction; }
    public long getAmountMinor() { return amountMinor; }
    public String getCurrency() { return currency; }
}
