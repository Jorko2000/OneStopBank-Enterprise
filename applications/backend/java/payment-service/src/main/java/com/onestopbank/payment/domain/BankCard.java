package com.onestopbank.payment.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name="bank_cards", indexes=@Index(name="idx_cards_owner", columnList="customer_id"))
public class BankCard {
    @Id private UUID id;
    @Column(name="customer_id", nullable=false, length=100) private String customerId;
    @Column(name="account_id", nullable=false) private UUID accountId;
    @Column(nullable=false, length=3) private String currency;
    @Column(nullable=false, length=20) private String status;
    @Column(name="per_transaction_limit_minor", nullable=false) private long perTransactionLimitMinor;
    @Column(name="daily_limit_minor", nullable=false) private long dailyLimitMinor;
    @Column(name="spent_today_minor", nullable=false) private long spentTodayMinor;
    @Column(name="spend_date", nullable=false) private LocalDate spendDate;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Version private long version;

    protected BankCard() {}
    public BankCard(UUID id, String owner, UUID accountId, String currency, long perTx, long daily) {
        if (perTx <= 0 || daily <= 0 || perTx > daily) throw new IllegalArgumentException("Invalid card limits");
        this.id=id; this.customerId=owner; this.accountId=accountId;
        this.currency=currency.toUpperCase(); this.status="ACTIVE";
        this.perTransactionLimitMinor=perTx; this.dailyLimitMinor=daily;
        this.spentTodayMinor=0; this.spendDate=LocalDate.now(); this.createdAt=Instant.now();
    }
    public void freeze() {
        if (!"ACTIVE".equals(status)) throw new IllegalStateException("Card is not active");
        status="FROZEN";
    }
    public void unfreeze() {
        if (!"FROZEN".equals(status)) throw new IllegalStateException("Card is not frozen");
        status="ACTIVE";
    }
    public void block() {
        if ("CLOSED".equals(status) || "EXPIRED".equals(status))
            throw new IllegalStateException("Closed or expired cards cannot be blocked");
        status="BLOCKED";
    }
    public void close() {
        if ("CLOSED".equals(status)) throw new IllegalStateException("Card is already closed");
        status="CLOSED";
    }
    public void markExpired() {
        if ("CLOSED".equals(status)) throw new IllegalStateException("Closed card cannot be expired");
        status="EXPIRED";
    }
    public void updateLimits(long perTx, long daily) {
        if (perTx <= 0 || daily <= 0 || perTx > daily) throw new IllegalArgumentException("Invalid card limits");
        perTransactionLimitMinor=perTx; dailyLimitMinor=daily;
    }
    public void authorize(long amount, String paymentCurrency) {
        if (!"ACTIVE".equals(status)) throw new IllegalStateException("Card is not active");
        if (!currency.equalsIgnoreCase(paymentCurrency)) throw new IllegalArgumentException("Currency mismatch");
        if (amount <= 0) throw new IllegalArgumentException("Amount must be positive");
        if (amount > perTransactionLimitMinor) throw new IllegalStateException("Per-transaction limit exceeded");
        LocalDate today=LocalDate.now();
        if (!today.equals(spendDate)) { spendDate=today; spentTodayMinor=0; }
        if (Math.addExact(spentTodayMinor, amount) > dailyLimitMinor) throw new IllegalStateException("Daily limit exceeded");
        spentTodayMinor=Math.addExact(spentTodayMinor, amount);
    }
    public UUID getId(){return id;} public String getCustomerId(){return customerId;}
    public UUID getAccountId(){return accountId;} public String getCurrency(){return currency;}
    public String getStatus(){return status;} public long getPerTransactionLimitMinor(){return perTransactionLimitMinor;}
    public long getDailyLimitMinor(){return dailyLimitMinor;} public long getSpentTodayMinor(){return spentTodayMinor;}
    public Instant getCreatedAt(){return createdAt;}
}
