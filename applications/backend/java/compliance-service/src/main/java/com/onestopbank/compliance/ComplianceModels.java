package com.onestopbank.compliance;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
public final class ComplianceModels {
 private ComplianceModels(){}
 public record KycCreate(@NotBlank @Size(max=120) String customerId,
   @NotBlank @Size(max=200) String legalName,@Pattern(regexp="[A-Za-z]{2}") String countryCode,
   LocalDate dateOfBirth,@Size(max=200) String evidenceReference){}
 public record KycReview(@NotBlank String decision,@NotBlank String riskRating,
   @NotBlank @Size(max=1000) String rationale){}
 public record KycView(String customerId,String legalName,String countryCode,LocalDate dateOfBirth,
   String status,String riskRating,String evidenceReference,String reviewedBy,Instant reviewedAt,Instant updatedAt){}
 public record MonitorTransaction(@NotBlank @Size(max=120) String sourceEventId,
   @NotBlank @Size(max=120) String customerId,@NotBlank @Size(max=120) String transactionId,
   @Positive long amountMinor,@Pattern(regexp="[A-Za-z]{3}") String currency){}
 public record PostedTransactionEvent(@NotBlank @Size(max=120) String eventId,
   @NotBlank @Size(max=120) String eventType,String customerId,String transactionId,
   @Positive long amountMinor,@Pattern(regexp="[A-Za-z]{3}") String currency){}
 public record SarCreate(@NotBlank @Size(max=120) String alertId,@NotBlank @Size(max=5000) String narrative){}
 public record SarReview(@NotBlank String status,@NotBlank @Size(max=5000) String narrative){}
 public record SarView(UUID id,UUID alertId,String status,String narrative,String createdBy,
   String updatedBy,java.time.Instant createdAt,java.time.Instant updatedAt,java.time.Instant submittedAt){}
 public record AlertReview(@NotBlank String status,@NotBlank @Size(max=1000) String rationale){}
 public record AlertView(UUID id,String sourceEventId,String customerId,String transactionId,
   long amountMinor,String currency,String ruleCodes,String severity,String status,String rationale,
   Instant createdAt,String reviewedBy,Instant reviewedAt){}
 public record AuditView(String targetType,String targetId,String action,String actorSubject,String rationale,Instant createdAt){}
 public record CaseAssign(@NotBlank @Size(max=120) String investigatorSubject){}
 public record CaseStatus(@NotBlank String status,@NotBlank @Size(max=1000) String rationale){}
 public record CaseNoteCreate(@NotBlank String noteType,@NotBlank @Size(max=5000) String content){}
 public record FraudCaseView(UUID id,UUID alertId,String status,String priority,String assignedTo,Instant createdAt,Instant updatedAt,List<CaseNoteView> notes){}
 public record CaseNoteView(UUID id,String author,String noteType,String content,Instant createdAt){}
 public record GraphFindingIntake(@NotBlank @Size(max=120) String findingId,
   @NotBlank @Size(max=80) String pattern,@Min(0) @Max(100) int riskScore,
   @NotBlank @Pattern(regexp="[A-Za-z]{3}") String currency,@Positive long totalAmountMinor,
   @NotEmpty @Size(max=10) List<@NotBlank @Size(max=120) String> accounts,
   @NotEmpty @Size(max=10) List<@NotBlank @Size(max=80) String> reasons,
   @Positive int observedTransfers){}
 public record ScreeningRequest(@NotBlank @Size(max=200) String legalName,@Pattern(regexp="[A-Za-z]{2}") String countryCode){}
 public record ScreeningResult(String outcome,String explanation,boolean requiresHumanReview){}
}
