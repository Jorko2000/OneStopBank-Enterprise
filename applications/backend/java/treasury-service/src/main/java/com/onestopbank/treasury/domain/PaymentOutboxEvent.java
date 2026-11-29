package com.onestopbank.treasury.domain;
import java.time.Instant; import java.util.UUID;
public record PaymentOutboxEvent(UUID eventId,UUID aggregateId,String eventType,String payload,Instant occurredAt,int deliveryAttempts,Instant nextAttemptAt){
 public PaymentOutboxEvent{if(eventId==null||aggregateId==null||occurredAt==null||nextAttemptAt==null)throw new IllegalArgumentException("event identity and timestamps are required");if(eventType==null||eventType.isBlank()||payload==null||payload.isBlank())throw new IllegalArgumentException("eventType and payload are required");if(deliveryAttempts<0)throw new IllegalArgumentException("deliveryAttempts cannot be negative");}
 public PaymentOutboxEvent failedAttempt(Instant retryAt){return new PaymentOutboxEvent(eventId,aggregateId,eventType,payload,occurredAt,deliveryAttempts+1,retryAt);}
}
