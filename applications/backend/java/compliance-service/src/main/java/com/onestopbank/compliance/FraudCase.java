package com.onestopbank.compliance;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity
@Table(name="fraud_cases", indexes={@Index(name="idx_fraud_case_queue",columnList="status,priority,updated_at")})
public class FraudCase {
 @Id private UUID id;
 @Column(name="alert_id",nullable=false,unique=true) private UUID alertId;
 @Column(nullable=false,length=20) private String status;
 @Column(nullable=false,length=20) private String priority;
 @Column(name="assigned_to",length=120) private String assignedTo;
 @Column(name="created_at",nullable=false) private Instant createdAt;
 @Column(name="updated_at",nullable=false) private Instant updatedAt;
 @Version private long version;
 protected FraudCase(){}
 public FraudCase(UUID alertId,String priority){this.id=UUID.randomUUID();this.alertId=alertId;this.priority=priority;this.status="NEW";this.createdAt=Instant.now();this.updatedAt=createdAt;}
 public void assign(String investigator){if(investigator==null||investigator.isBlank()||investigator.length()>120)throw new IllegalArgumentException("A valid investigator subject is required");if(status.equals("CLOSED"))throw new IllegalStateException("Closed cases cannot be assigned");assignedTo=investigator;status="IN_PROGRESS";updatedAt=Instant.now();}
 public void transition(String next){if(!java.util.Set.of("IN_PROGRESS","ESCALATED","CLOSED").contains(next))throw new IllegalArgumentException("Unsupported case status");if(status.equals("CLOSED"))throw new IllegalStateException("Closed cases cannot be changed");status=next;updatedAt=Instant.now();}
 public UUID getId(){return id;} public UUID getAlertId(){return alertId;} public String getStatus(){return status;} public String getPriority(){return priority;} public String getAssignedTo(){return assignedTo;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
