package com.onestopbank.transaction.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transfers", uniqueConstraints = {
        @UniqueConstraint(name = "uk_transfer_idempotency", columnNames = "idempotency_key")
})
public class Transfer {
    @Id
    private UUID id;

    @Version
    private long version;

    @Column(name = "idempotency_key", nullable = false, length = 120)
    private String idempotencyKey;

    @Column(name = "customer_id", nullable = false, length = 100)
    private String customerId;

    @Column(name = "source_account_id", nullable = false)
    private UUID sourceAccountId;

    @Column(name = "destination_account_id", nullable = false)
    private UUID destinationAccountId;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, length = 120)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private TransactionStatus status;

    @Column(name = "risk_decision", length = 30)
    private String riskDecision;

    @Column(name = "risk_score")
    private Integer riskScore;

    @Column(name = "ledger_transaction_id")
    private UUID ledgerTransactionId;

    @Column(name = "review_reason", length = 500)
    private String reviewReason;

    @Column(name = "reviewed_by", length = 100)
    private String reviewedBy;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Transfer() {}

    public Transfer(String idempotencyKey, String customerId, UUID source, UUID destination,
                    long amountMinor, String currency, String reference) {
        this.id = UUID.randomUUID();
        this.idempotencyKey = idempotencyKey;
        this.customerId = customerId;
        this.sourceAccountId = source;
        this.destinationAccountId = destination;
        this.amountMinor = amountMinor;
        this.currency = currency;
        this.reference = reference;
        this.status = TransactionStatus.RECEIVED;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public void transition(TransactionStatus next) {
        boolean allowed = switch (status) {
            case RECEIVED -> next == TransactionStatus.VALIDATING;
            case VALIDATING -> next == TransactionStatus.RISK_REVIEW || next == TransactionStatus.REJECTED;
            case RISK_REVIEW -> next == TransactionStatus.APPROVED
                    || next == TransactionStatus.MANUAL_REVIEW || next == TransactionStatus.REJECTED;
            case APPROVED -> next == TransactionStatus.POSTED || next == TransactionStatus.FAILED;
            case POSTED -> next == TransactionStatus.COMPLETED;
            default -> false;
        };
        if (!allowed) {
            throw new IllegalStateException("Invalid transaction transition: " + status + " -> " + next);
        }
        status = next;
        updatedAt = Instant.now();
    }

    public void recordRisk(String decision, int score) {
        this.riskDecision = decision;
        this.riskScore = score;
        this.updatedAt = Instant.now();
    }

    public void recordLedgerPosting(UUID ledgerId) {
        this.ledgerTransactionId = ledgerId;
        this.updatedAt = Instant.now();
    }

    public void review(String decision, String reason, String reviewer) {
        if (status != TransactionStatus.MANUAL_REVIEW) {
            throw new IllegalStateException("Only transactions awaiting manual review can be reviewed");
        }
        if ("REJECT".equalsIgnoreCase(decision)) {
            status = TransactionStatus.REJECTED;
        } else if ("APPROVE".equalsIgnoreCase(decision)) {
            // Approval releases the transfer for a separate posting/recovery workflow.
            status = TransactionStatus.APPROVED;
        } else {
            throw new IllegalArgumentException("Decision must be APPROVE or REJECT");
        }
        this.reviewReason = reason == null ? "" : reason.substring(0, Math.min(500, reason.length()));
        this.reviewedBy = reviewer;
        this.riskDecision = "MANUAL_" + decision.toUpperCase(java.util.Locale.ROOT);
        this.updatedAt = Instant.now();
    }

    public String getReviewReason() { return reviewReason; }
    public String getReviewedBy() { return reviewedBy; }

    public void fail(String reason) {
        if (status != TransactionStatus.APPROVED) {
            throw new IllegalStateException("Only an approved transaction can fail during posting");
        }
        this.status = TransactionStatus.FAILED;
        this.failureReason = reason == null ? "Posting failed" : reason.substring(0, Math.min(500, reason.length()));
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public String getCustomerId() { return customerId; }
    public UUID getSourceAccountId() { return sourceAccountId; }
    public UUID getDestinationAccountId() { return destinationAccountId; }
    public long getAmountMinor() { return amountMinor; }
    public String getCurrency() { return currency; }
    public String getReference() { return reference; }
    public TransactionStatus getStatus() { return status; }
    public String getRiskDecision() { return riskDecision; }
    public Integer getRiskScore() { return riskScore; }
    public UUID getLedgerTransactionId() { return ledgerTransactionId; }
    public String getFailureReason() { return failureReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
