package com.onestopbank.transaction.operations;
import jakarta.persistence.*; import java.time.Instant; import java.util.UUID;
@Entity @Table(name="payment_operations_audit")
public class PaymentOperationsAudit {
 @Id private UUID auditId; @Column(name="payment_id",nullable=false) private UUID paymentId; @Column(name="actor_id",nullable=false,length=180) private String actorId;
 @Column(name="action",nullable=false,length=60) private String action; @Column(name="reason",nullable=false,length=500) private String reason; @Column(name="occurred_at",nullable=false) private Instant occurredAt;
 protected PaymentOperationsAudit(){} public PaymentOperationsAudit(UUID paymentId,String actor,String action,String reason,Instant at){this.auditId=UUID.randomUUID();this.paymentId=paymentId;this.actorId=actor;this.action=action;this.reason=reason;this.occurredAt=at;}
 public String action(){return action;} public String actorId(){return actorId;} public String reason(){return reason;} public Instant occurredAt(){return occurredAt;}
}
