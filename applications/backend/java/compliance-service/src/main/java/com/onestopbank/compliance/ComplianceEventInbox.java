package com.onestopbank.compliance;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="compliance_event_inbox")
public class ComplianceEventInbox {
 @Id @Column(name="event_id",length=120) private String eventId;
 @Column(name="event_type",nullable=false,length=120) private String eventType;
 @Column(name="processed_at",nullable=false) private Instant processedAt;
 protected ComplianceEventInbox(){}
 public ComplianceEventInbox(String id,String type){eventId=id;eventType=type;processedAt=Instant.now();}
}
