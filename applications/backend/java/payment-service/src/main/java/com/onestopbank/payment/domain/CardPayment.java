package com.onestopbank.payment.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="card_payments", uniqueConstraints=@UniqueConstraint(name="uk_payment_idempotency", columnNames="idempotency_key"),
       indexes=@Index(name="idx_payment_card", columnList="card_id"))
public class CardPayment {
    @Id private UUID id;
    @Column(name="card_id", nullable=false) private UUID cardId;
    @Column(name="account_id", nullable=false) private UUID accountId;
    @Column(name="customer_id", nullable=false, length=100) private String customerId;
    @Column(name="merchant_id", nullable=false, length=120) private String merchantId;
    @Column(name="idempotency_key", nullable=false, length=120) private String idempotencyKey;
    @Column(name="amount_minor", nullable=false) private long amountMinor;
    @Column(name="captured_minor", nullable=false) private long capturedMinor;
    @Column(name="refunded_minor", nullable=false) private long refundedMinor;
    @Column(nullable=false, length=3) private String currency;
    @Column(nullable=false, length=30) private String status;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    @Version private long version;

    protected CardPayment() {}
    public CardPayment(UUID id, UUID cardId, UUID accountId, String customerId, String merchantId, String key, long amount, String currency) {
        this.id=id; this.cardId=cardId; this.accountId=accountId; this.customerId=customerId; this.merchantId=merchantId;
        this.idempotencyKey=key; this.amountMinor=amount; this.currency=currency.toUpperCase();
        this.status="AUTHORIZED"; this.createdAt=Instant.now(); this.updatedAt=createdAt;
    }
    public void capture(long amount) {
        if (!"AUTHORIZED".equals(status)) throw new IllegalStateException("Only authorized payments can be captured");
        if (amount <= 0 || amount > amountMinor) throw new IllegalArgumentException("Invalid capture amount");
        capturedMinor=amount; status="CAPTURED"; updatedAt=Instant.now();
    }
    public void reverse() {
        if (!"AUTHORIZED".equals(status)) throw new IllegalStateException("Only authorized payments can be reversed");
        status="REVERSED"; updatedAt=Instant.now();
    }
    public void refund(long amount) {
        if (!"CAPTURED".equals(status) && !"PARTIALLY_REFUNDED".equals(status)) throw new IllegalStateException("Payment is not refundable");
        if (amount <= 0 || Math.addExact(refundedMinor,amount) > capturedMinor) throw new IllegalArgumentException("Refund exceeds captured amount");
        refundedMinor=Math.addExact(refundedMinor,amount);
        status=refundedMinor==capturedMinor ? "REFUNDED" : "PARTIALLY_REFUNDED";
        updatedAt=Instant.now();
    }
    public UUID getId(){return id;} public UUID getCardId(){return cardId;} public UUID getAccountId(){return accountId;} public String getCustomerId(){return customerId;}
    public String getMerchantId(){return merchantId;} public String getStatus(){return status;}
    public long getAmountMinor(){return amountMinor;} public long getCapturedMinor(){return capturedMinor;}
    public long getRefundedMinor(){return refundedMinor;} public String getCurrency(){return currency;}
    public Instant getCreatedAt(){return createdAt;}
}
