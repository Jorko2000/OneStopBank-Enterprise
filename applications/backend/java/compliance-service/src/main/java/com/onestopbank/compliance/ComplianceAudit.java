package com.onestopbank.compliance;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="compliance_audit")
public class ComplianceAudit {
 @Id private UUID id;
 @Column(name="target_type",nullable=false,length=40) private String targetType;
 @Column(name="target_id",nullable=false,length=120) private String targetId;
 @Column(nullable=false,length=40) private String action;
 @Column(name="actor_subject",nullable=false,length=120) private String actorSubject;
 @Column(nullable=false,length=1000) private String rationale;
 @Column(name="created_at",nullable=false) private Instant createdAt;
 protected ComplianceAudit() {}
 public ComplianceAudit(String type,String id,String action,String actor,String rationale) {
  this.id=UUID.randomUUID(); targetType=type; targetId=id; this.action=action;
  actorSubject=actor; this.rationale=rationale; createdAt=Instant.now();
 }
 public String getTargetType(){return targetType;} public String getTargetId(){return targetId;}
 public String getAction(){return action;} public String getActorSubject(){return actorSubject;}
 public String getRationale(){return rationale;} public Instant getCreatedAt(){return createdAt;}
}
