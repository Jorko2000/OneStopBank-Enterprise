package com.onestopbank.compliance;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="fraud_case_notes",indexes=@Index(name="idx_case_notes_case_time",columnList="case_id,created_at"))
public class FraudCaseNote {
 @Id private UUID id;
 @Column(name="case_id",nullable=false) private UUID caseId;
 @Column(name="author_subject",nullable=false,length=120) private String author;
 @Column(nullable=false,length=30) private String noteType;
 @Column(nullable=false,columnDefinition="TEXT") private String content;
 @Column(name="created_at",nullable=false) private Instant createdAt;
 protected FraudCaseNote(){}
 public FraudCaseNote(UUID caseId,String author,String noteType,String content){this.id=UUID.randomUUID();this.caseId=caseId;this.author=author;this.noteType=noteType;this.content=content;this.createdAt=Instant.now();}
 public UUID getId(){return id;} public UUID getCaseId(){return caseId;} public String getAuthor(){return author;} public String getNoteType(){return noteType;} public String getContent(){return content;} public Instant getCreatedAt(){return createdAt;}
}
