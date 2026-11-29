package com.onestopbank.ledger.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "operations_audit_events", indexes = {
        @Index(name = "idx_operations_audit_created", columnList = "created_at"),
        @Index(name = "idx_operations_audit_target", columnList = "target_type,target_id")
})
public class OperationsAuditEvent {
    @Id private UUID id;
    @Column(name="actor_subject", nullable=false, length=120) private String actorSubject;
    @Column(name="action", nullable=false, length=60) private String action;
    @Column(name="target_type", nullable=false, length=40) private String targetType;
    @Column(name="target_id", nullable=false, length=80) private String targetId;
    @Column(name="reason", nullable=false, length=500) private String reason;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    protected OperationsAuditEvent() {}
    public OperationsAuditEvent(String actor, String action, String targetType, String targetId, String reason) {
        this.id=UUID.randomUUID(); this.actorSubject=actor; this.action=action;
        this.targetType=targetType; this.targetId=targetId; this.reason=reason; this.createdAt=Instant.now();
    }
    public UUID getId(){return id;}
    public String getActorSubject(){return actorSubject;}
    public String getAction(){return action;}
    public String getTargetType(){return targetType;}
    public String getTargetId(){return targetId;}
    public String getReason(){return reason;}
    public Instant getCreatedAt(){return createdAt;}
}
