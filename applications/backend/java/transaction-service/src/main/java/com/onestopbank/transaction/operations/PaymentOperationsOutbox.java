package com.onestopbank.transaction.operations;
import jakarta.persistence.*; import java.time.Instant; import java.util.UUID;
@Entity @Table(name="payment_operations_outbox")
public class PaymentOperationsOutbox {
 @Id private UUID eventId; @Column(name="aggregate_id",nullable=false) private UUID aggregateId; @Column(name="event_type",nullable=false,length=100) private String eventType;
 @Column(name="payload",nullable=false,columnDefinition="text") private String payload; @Column(name="occurred_at",nullable=false) private Instant occurredAt; @Column(name="published_at") private Instant publishedAt;
 protected PaymentOperationsOutbox(){} public PaymentOperationsOutbox(UUID aggregate,String type,String payload,Instant at){eventId=UUID.randomUUID();aggregateId=aggregate;eventType=type;this.payload=payload;occurredAt=at;}
}
