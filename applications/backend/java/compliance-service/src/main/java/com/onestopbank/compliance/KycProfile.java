package com.onestopbank.compliance;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="kyc_profiles")
public class KycProfile {
 @Id @Column(name="customer_id",length=120) private String customerId;
 @Column(name="legal_name",nullable=false,length=200) private String legalName;
 @Column(name="country_code",nullable=false,length=2) private String countryCode;
 @Column(name="date_of_birth") private LocalDate dateOfBirth;
 @Column(nullable=false,length=20) private String status;
 @Column(name="risk_rating",nullable=false,length=20) private String riskRating;
 @Column(name="evidence_reference",length=200) private String evidenceReference;
 @Column(name="reviewed_by",length=120) private String reviewedBy;
 @Column(name="reviewed_at") private Instant reviewedAt;
 @Column(name="updated_at",nullable=false) private Instant updatedAt;
 protected KycProfile() {}
 public KycProfile(String id,String name,String country,LocalDate dob,String evidence) {
  customerId=id; legalName=name; countryCode=country.toUpperCase(); dateOfBirth=dob;
  evidenceReference=evidence; status="PENDING"; riskRating="MEDIUM"; updatedAt=Instant.now();
 }
 public void review(String decision,String rating,String reviewer) {
  status=decision; riskRating=rating; reviewedBy=reviewer; reviewedAt=Instant.now(); updatedAt=reviewedAt;
 }
 public String getCustomerId(){return customerId;} public String getLegalName(){return legalName;}
 public String getCountryCode(){return countryCode;} public LocalDate getDateOfBirth(){return dateOfBirth;}
 public String getStatus(){return status;} public String getRiskRating(){return riskRating;}
 public String getEvidenceReference(){return evidenceReference;} public String getReviewedBy(){return reviewedBy;}
 public Instant getReviewedAt(){return reviewedAt;} public Instant getUpdatedAt(){return updatedAt;}
}
