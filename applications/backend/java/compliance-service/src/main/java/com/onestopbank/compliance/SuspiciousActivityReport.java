package com.onestopbank.compliance;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="suspicious_activity_reports")
public class SuspiciousActivityReport {
 @Id private UUID id;
 @Column(name="alert_id",nullable=false,unique=true) private UUID alertId;
 @Column(nullable=false,length=20) private String status;
 @Column(nullable=false,columnDefinition="TEXT") private String narrative;
 @Column(name="created_by",nullable=false,length=120) private String createdBy;
 @Column(name="updated_by",nullable=false,length=120) private String updatedBy;
 @Column(name="created_at",nullable=false) private Instant createdAt;
 @Column(name="updated_at",nullable=false) private Instant updatedAt;
 @Column(name="submitted_at") private Instant submittedAt;
 protected SuspiciousActivityReport(){}
 public SuspiciousActivityReport(UUID alert,String narrative,String actor){
  id=UUID.randomUUID();alertId=alert;status="DRAFT";this.narrative=narrative;
  createdBy=actor;updatedBy=actor;createdAt=Instant.now();updatedAt=createdAt;
 }
 public void transition(String next,String text,String actor){
  if(text==null||text.isBlank()||text.length()>5000) throw new IllegalArgumentException("Narrative of 1–5000 characters is required");
  boolean allowed=switch(status){
   case "DRAFT" -> next.equals("IN_REVIEW")||next.equals("REJECTED");
   case "IN_REVIEW" -> next.equals("APPROVED")||next.equals("REJECTED");
   case "APPROVED" -> next.equals("SUBMITTED")||next.equals("REJECTED");
   default -> false;
  };
  if(!allowed) throw new IllegalStateException("Invalid SAR workflow transition: "+status+" -> "+next);
  if(!java.util.Set.of("IN_REVIEW","APPROVED","SUBMITTED","REJECTED").contains(next))
   throw new IllegalArgumentException("Unsupported SAR status");
  status=next;narrative=text;updatedBy=actor;updatedAt=Instant.now();
  if(next.equals("SUBMITTED")) submittedAt=updatedAt;
 }
 public UUID getId(){return id;} public UUID getAlertId(){return alertId;} public String getStatus(){return status;}
 public String getNarrative(){return narrative;} public String getCreatedBy(){return createdBy;}
 public String getUpdatedBy(){return updatedBy;} public Instant getCreatedAt(){return createdAt;}
 public Instant getUpdatedAt(){return updatedAt;} public Instant getSubmittedAt(){return submittedAt;}
}
