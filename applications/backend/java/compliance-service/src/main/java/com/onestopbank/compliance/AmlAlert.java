package com.onestopbank.compliance;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="aml_alerts",indexes=@Index(name="idx_aml_alerts_status_created",columnList="status,created_at"))
public class AmlAlert {
 @Id private UUID id;
 @Column(name="source_event_id",nullable=false,unique=true,length=120) private String sourceEventId;
 @Column(name="customer_id",nullable=false,length=120) private String customerId;
 @Column(name="transaction_id",nullable=false,length=120) private String transactionId;
 @Column(name="amount_minor",nullable=false) private long amountMinor;
 @Column(nullable=false,length=3) private String currency;
 @Column(name="rule_codes",nullable=false,columnDefinition="TEXT") private String ruleCodes;
 @Column(nullable=false,length=20) private String severity;
 @Column(nullable=false,length=20) private String status;
 @Column(columnDefinition="TEXT") private String rationale;
 @Column(name="created_at",nullable=false) private Instant createdAt;
 @Column(name="updated_at",nullable=false) private Instant updatedAt;
 @Column(name="reviewed_by",length=120) private String reviewedBy;
 @Column(name="reviewed_at") private Instant reviewedAt;
 protected AmlAlert() {}
 public AmlAlert(String event,String customer,String tx,long amount,String currency,String rules,String severity) {
  id=UUID.randomUUID(); sourceEventId=event; customerId=customer; transactionId=tx;
  amountMinor=amount; this.currency=currency.toUpperCase(); ruleCodes=rules;
  this.severity=severity; status="OPEN"; createdAt=Instant.now(); updatedAt=createdAt;
 }
 public void review(String next,String reason,String actor) {
  if (!java.util.Set.of("UNDER_REVIEW","ESCALATED","CLOSED_FALSE_POSITIVE","CLOSED_REPORTED").contains(next))
   throw new IllegalArgumentException("Unsupported alert status");
  if (reason==null || reason.isBlank() || reason.length()>1000) throw new IllegalArgumentException("A rationale of 1–1000 characters is required");
  if (status.startsWith("CLOSED_")) throw new IllegalStateException("Closed alerts cannot be changed");
  status=next; rationale=reason; reviewedBy=actor; reviewedAt=Instant.now(); updatedAt=reviewedAt;
 }
 public UUID getId(){return id;} public String getSourceEventId(){return sourceEventId;}
 public String getCustomerId(){return customerId;} public String getTransactionId(){return transactionId;}
 public long getAmountMinor(){return amountMinor;} public String getCurrency(){return currency;}
 public String getRuleCodes(){return ruleCodes;} public String getSeverity(){return severity;}
 public String getStatus(){return status;} public String getRationale(){return rationale;}
 public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
 public String getReviewedBy(){return reviewedBy;} public Instant getReviewedAt(){return reviewedAt;}
}
