package com.onestopbank.transaction.operations;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity @Table(name="payment_operations_record", indexes={@Index(name="idx_ops_payment_created",columnList="created_at DESC"),@Index(name="idx_ops_payment_status",columnList="status")})
public class OperationalPayment {
 @Id @Column(name="payment_id", nullable=false, updatable=false) private UUID paymentId;
 @Column(name="payment_reference",nullable=false,unique=true,length=120) private String paymentReference;
 @Column(name="amount_minor",nullable=false) private long amountMinor;
 @Column(nullable=false,length=3) private String currency;
 @Column(nullable=false,length=32) private String status;
 @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
 @Column(name="updated_at",nullable=false) private Instant updatedAt;
 @Version private long version;
 protected OperationalPayment() {}
 public OperationalPayment(UUID id,String reference,long amountMinor,String currency,String status,Instant createdAt) {
  if(id==null||reference==null||reference.isBlank()||amountMinor<=0||currency==null||!currency.matches("[A-Z]{3}")||status==null||status.isBlank()||createdAt==null) throw new IllegalArgumentException("invalid operational payment");
  this.paymentId=id;this.paymentReference=reference;this.amountMinor=amountMinor;this.currency=currency;this.status=status;this.createdAt=createdAt;this.updatedAt=createdAt;
 }
 public void queueReplay(Instant now) { if(!"FAILED".equals(status)&&!"RECONCILIATION_REQUIRED".equals(status)) throw new IllegalStateException("payment is not eligible for replay"); status="RETRY_QUEUED";updatedAt=now; }
 public UUID getPaymentId(){return paymentId;} public String getPaymentReference(){return paymentReference;} public long getAmountMinor(){return amountMinor;} public String getCurrency(){return currency;} public String getStatus(){return status;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;} public long getVersion(){return version;}
}
