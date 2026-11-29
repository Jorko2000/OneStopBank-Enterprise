package com.onestopbank.transaction.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="transfer_review_audit")
public class TransferReviewAudit {
    @Id private UUID id;
    @Column(name="transfer_id",nullable=false) private UUID transferId;
    @Column(name="actor_subject",nullable=false,length=120) private String actorSubject;
    @Column(name="decision",nullable=false,length=20) private String decision;
    @Column(name="reason",nullable=false,length=500) private String reason;
    @Column(name="created_at",nullable=false) private Instant createdAt;
    protected TransferReviewAudit() {}
    public UUID getTransferId() { return transferId; }
    public String getActorSubject() { return actorSubject; }
    public String getDecision() { return decision; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
    public TransferReviewAudit(UUID transferId,String actor,String decision,String reason) {
        this.id=UUID.randomUUID();this.transferId=transferId;this.actorSubject=actor;
        this.decision=decision;this.reason=reason;this.createdAt=Instant.now();
    }
}
