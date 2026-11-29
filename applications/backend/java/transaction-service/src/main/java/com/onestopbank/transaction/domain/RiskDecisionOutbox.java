package com.onestopbank.transaction.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "risk_decision_outbox", indexes = {
        @Index(name = "idx_risk_outbox_status_created", columnList = "status, created_at")
})
public class RiskDecisionOutbox {
    @Id private UUID id;
    @Column(name = "aggregate_id", nullable = false) private UUID aggregateId;
    @Column(name = "event_type", nullable = false, length = 80) private String eventType;
    @Column(name = "payload", nullable = false, columnDefinition = "TEXT") private String payload;
    @Column(name = "status", nullable = false, length = 20) private String status;
    @Column(name = "attempts", nullable = false) private int attempts;
    @Column(name = "next_attempt_at", nullable = false) private Instant nextAttemptAt;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "published_at") private Instant publishedAt;
    @Column(name = "last_error", length = 500) private String lastError;

    protected RiskDecisionOutbox() {}

    public RiskDecisionOutbox(UUID aggregateId, String eventType, String payload) {
        this.id = UUID.randomUUID();
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.payload = payload;
        this.status = "PENDING";
        this.attempts = 0;
        this.createdAt = Instant.now();
        this.nextAttemptAt = createdAt;
    }

    public void published() { this.status = "PUBLISHED"; this.publishedAt = Instant.now(); this.lastError = null; }
    public void failed(String message) {
        this.attempts++;
        this.status = "PENDING";
        this.lastError = message == null ? "publish_failed" : message.substring(0, Math.min(500, message.length()));
        long delay = Math.min(300, 1L << Math.min(attempts, 8));
        this.nextAttemptAt = Instant.now().plusSeconds(delay);
    }
    public UUID getId() { return id; }
    public UUID getAggregateId() { return aggregateId; }
    public String getEventType() { return eventType; }
    public String getPayload() { return payload; }
    public String getStatus() { return status; }
    public int getAttempts() { return attempts; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public Instant getCreatedAt() { return createdAt; }
}
