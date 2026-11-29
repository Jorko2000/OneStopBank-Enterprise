package com.onestopbank.ledger.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ledger_accounts", indexes = {
        @Index(name = "idx_ledger_accounts_customer", columnList = "customer_id")
})
public class Account {
    @Id
    private UUID id;

    @Column(name = "customer_id", nullable = false, length = 100)
    private String customerId;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "balance_minor", nullable = false)
    private long balanceMinor;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Account() {}

    public Account(UUID id, String customerId, String currency) {
        this.id = id;
        this.customerId = customerId;
        this.currency = currency.toUpperCase();
        this.balanceMinor = 0L;
        this.status = "ACTIVE";
        this.createdAt = Instant.now();
    }

    public void freeze() {
        if (!"ACTIVE".equals(status)) throw new IllegalStateException("Only active accounts can be frozen");
        status = "FROZEN";
    }

    public void unfreeze() {
        if (!"FROZEN".equals(status)) throw new IllegalStateException("Only frozen accounts can be unfrozen");
        status = "ACTIVE";
    }

    public void debit(long amountMinor) {
        if (!"ACTIVE".equals(status)) throw new IllegalStateException("Account is not active");
        if (amountMinor <= 0) throw new IllegalArgumentException("Amount must be positive");
        if (balanceMinor < amountMinor) throw new InsufficientFundsException();
        balanceMinor = Math.subtractExact(balanceMinor, amountMinor);
    }

    public void credit(long amountMinor) {
        if (!"ACTIVE".equals(status)) throw new IllegalStateException("Account is not active");
        if (amountMinor <= 0) throw new IllegalArgumentException("Amount must be positive");
        balanceMinor = Math.addExact(balanceMinor, amountMinor);
    }

    public UUID getId() { return id; }
    public String getCustomerId() { return customerId; }
    public String getCurrency() { return currency; }
    public long getBalanceMinor() { return balanceMinor; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
