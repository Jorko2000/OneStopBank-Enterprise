package com.onestopbank.compliance;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Service
public class ComplianceApplicationService {
 private final KycRepository kyc;
 private final AmlAlertRepository alerts;
 private final ComplianceAuditRepository audit;
 private final ComplianceEventInboxRepository inbox;
 private final SuspiciousActivityReportRepository reports;
 private final FraudCaseRepository cases;
 private final FraudCaseNoteRepository caseNotes;
 private final long threshold;
 public ComplianceApplicationService(KycRepository kyc,AmlAlertRepository alerts,ComplianceAuditRepository audit,
   ComplianceEventInboxRepository inbox,SuspiciousActivityReportRepository reports,
   FraudCaseRepository cases,FraudCaseNoteRepository caseNotes,
   @Value("${app.aml.high-value-threshold-minor:1000000}") long threshold) {
  this.kyc=kyc; this.alerts=alerts; this.audit=audit; this.inbox=inbox; this.reports=reports;
  this.cases=cases; this.caseNotes=caseNotes; this.threshold=threshold;
 }
 @Transactional
 public ComplianceModels.KycView createKyc(ComplianceModels.KycCreate r,String actor) {
  if(kyc.existsById(r.customerId())) throw new IllegalArgumentException("KYC profile already exists");
  var profile=kyc.save(new KycProfile(r.customerId(),r.legalName(),r.countryCode(),r.dateOfBirth(),r.evidenceReference()));
  audit.save(new ComplianceAudit("KYC",r.customerId(),"PROFILE_CREATED",actor,"Initial KYC profile submitted"));
  return view(profile);
 }
 @Transactional
 public ComplianceModels.KycView reviewKyc(String id,ComplianceModels.KycReview r,String actor) {
  var p=kyc.findById(id).orElseThrow(()->new NoSuchElementException("KYC profile not found"));
  String decision=r.decision().toUpperCase(Locale.ROOT), rating=r.riskRating().toUpperCase(Locale.ROOT);
  if(!Set.of("VERIFIED","REJECTED","EXPIRED").contains(decision)) throw new IllegalArgumentException("Decision must be VERIFIED, REJECTED or EXPIRED");
  if(!Set.of("LOW","MEDIUM","HIGH").contains(rating)) throw new IllegalArgumentException("Risk rating must be LOW, MEDIUM or HIGH");
  p.review(decision,rating,actor);
  audit.save(new ComplianceAudit("KYC",id,"KYC_"+decision,actor,r.rationale()));
  return view(p);
 }
 @Transactional(readOnly=true)
 public List<ComplianceModels.KycView> kycProfiles(){return kyc.findAll().stream().map(this::view).toList();}
 @Transactional
 public ComplianceModels.AlertView monitor(ComplianceModels.MonitorTransaction r) {
  var old=alerts.findBySourceEventId(r.sourceEventId());
  if(old.isPresent()) {
   if(cases.findByAlertId(old.get().getId()).isEmpty()) cases.save(new FraudCase(old.get().getId(),old.get().getSeverity()));
   return view(old.get());
  }
  var profile=kyc.findById(r.customerId()).orElse(null);
  List<String> rules=new ArrayList<>();
  if(r.amountMinor()>=threshold) rules.add("HIGH_VALUE_TRANSACTION");
  if(profile==null || !"VERIFIED".equals(profile.getStatus())) rules.add("KYC_NOT_VERIFIED");
  if(profile!=null && "HIGH".equals(profile.getRiskRating())) rules.add("HIGH_CUSTOMER_RISK_RATING");
  if(rules.isEmpty()) return null;
  String severity=rules.contains("KYC_NOT_VERIFIED")?"HIGH":r.amountMinor()>=threshold*5?"CRITICAL":"MEDIUM";
  var alert=alerts.save(new AmlAlert(r.sourceEventId(),r.customerId(),r.transactionId(),
    r.amountMinor(),r.currency(),String.join(",",rules),severity));
  audit.save(new ComplianceAudit("AML_ALERT",alert.getId().toString(),"ALERT_CREATED","SYSTEM",
    "Monitoring rules: "+String.join(",",rules)));
  var fraudCase=cases.save(new FraudCase(alert.getId(),severity));
  audit.save(new ComplianceAudit("FRAUD_CASE",fraudCase.getId().toString(),"CASE_CREATED","SYSTEM",
    "Investigation case opened automatically from AML alert"));
  return view(alert);
 }
 @Transactional
 public void consumePostedEvent(ComplianceModels.PostedTransactionEvent event) {
  if(inbox.existsById(event.eventId())) return;
  if(!"banking.transaction.posted".equals(event.eventType())) {
   inbox.save(new ComplianceEventInbox(event.eventId(),event.eventType()));
   return;
  }
  String customer=event.customerId()==null || event.customerId().isBlank()?"UNKNOWN":event.customerId();
  String tx=event.transactionId()==null || event.transactionId().isBlank()?event.eventId():event.transactionId();
  // Current ledger event schema lacks customer identity; flag for human review rather than infer a clearance.
  var request=new ComplianceModels.MonitorTransaction(event.eventId(),customer,tx,event.amountMinor(),event.currency());
  monitor(request);
  inbox.save(new ComplianceEventInbox(event.eventId(),event.eventType()));
 }
 @Transactional
 public ComplianceModels.FraudCaseView ingestGraphFinding(ComplianceModels.GraphFindingIntake r,String actor) {
  // Stable source key makes repeated UI submissions idempotent at the AML-alert boundary.
  String sourceKey;
  try {
   var digest=java.security.MessageDigest.getInstance("SHA-256").digest(r.findingId().getBytes(java.nio.charset.StandardCharsets.UTF_8));
   sourceKey="GRAPH-"+java.util.HexFormat.of().formatHex(digest).substring(0,48);
  } catch(java.security.NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
  var existing=alerts.findBySourceEventId(sourceKey);
  if(existing.isPresent()) {
   var existingCase=cases.findByAlertId(existing.get().getId()).orElseThrow();
   return caseView(existingCase);
  }
  String severity=r.riskScore()>=70?"HIGH":r.riskScore()>=40?"MEDIUM":"LOW";
  String accountSummary=String.join(" -> ",r.accounts());
  String rules="GRAPH_"+r.pattern()+","+String.join(",",r.reasons());
  var alert=alerts.save(new AmlAlert(sourceKey,"GRAPH_NETWORK",r.findingId(),r.totalAmountMinor(),
    r.currency(),rules,severity));
  var fraudCase=cases.save(new FraudCase(alert.getId(),severity));
  String evidence="Graph finding "+r.findingId()+"; pattern="+r.pattern()+"; score="+r.riskScore()+
    "/100; accounts="+accountSummary+"; transfers="+r.observedTransfers()+
    "; aggregateMinor="+r.totalAmountMinor()+" "+r.currency()+"; reasons="+String.join(",",r.reasons())+
    ". Heuristic triage signal only; analyst validation required.";
  caseNotes.save(new FraudCaseNote(fraudCase.getId(),actor,"INVESTIGATION",evidence));
  audit.save(new ComplianceAudit("AML_ALERT",alert.getId().toString(),"GRAPH_FINDING_INGESTED",actor,
    "Graph risk score "+r.riskScore()+"; pattern "+r.pattern()));
  audit.save(new ComplianceAudit("FRAUD_CASE",fraudCase.getId().toString(),"GRAPH_CASE_CREATED",actor,
    "Investigation opened from graph finding "+r.findingId()));
  return caseView(fraudCase);
 }
 @Transactional
 public ComplianceModels.SarView createSar(ComplianceModels.SarCreate r,String actor) {
  UUID alertId=UUID.fromString(r.alertId());
  alerts.findById(alertId).orElseThrow(()->new NoSuchElementException("AML alert not found"));
  var existing=reports.findByAlertId(alertId);
  if(existing.isPresent()) return sarView(existing.get());
  var report=reports.save(new SuspiciousActivityReport(alertId,r.narrative(),actor));
  audit.save(new ComplianceAudit("SAR",report.getId().toString(),"SAR_DRAFT_CREATED",actor,"Draft created from AML alert"));
  return sarView(report);
 }
 @Transactional(readOnly=true)
 public List<ComplianceModels.SarView> sarQueue(){
  return reports.findTop200ByOrderByUpdatedAtDesc().stream().map(this::sarView).toList();
 }
 @Transactional
 public ComplianceModels.SarView reviewSar(UUID id,ComplianceModels.SarReview r,String actor) {
  var report=reports.findById(id).orElseThrow(()->new NoSuchElementException("SAR draft not found"));
  String status=r.status().toUpperCase(Locale.ROOT);
  report.transition(status,r.narrative(),actor);
  audit.save(new ComplianceAudit("SAR",id.toString(),"SAR_"+status,actor,"Workflow transition recorded"));
  return sarView(report);
 }
 private ComplianceModels.SarView sarView(SuspiciousActivityReport r){
  return new ComplianceModels.SarView(r.getId(),r.getAlertId(),r.getStatus(),r.getNarrative(),
   r.getCreatedBy(),r.getUpdatedBy(),r.getCreatedAt(),r.getUpdatedAt(),r.getSubmittedAt());
 }
 @Transactional(readOnly=true)
 public List<ComplianceModels.AlertView> openAlerts(){
  return alerts.findTop200ByStatusInOrderByCreatedAtDesc(List.of("OPEN","UNDER_REVIEW","ESCALATED"))
    .stream().map(this::view).toList();
 }
 @Transactional
 public ComplianceModels.AlertView reviewAlert(UUID id,ComplianceModels.AlertReview r,String actor){
  var alert=alerts.findById(id).orElseThrow(()->new NoSuchElementException("AML alert not found"));
  String status=r.status().toUpperCase(Locale.ROOT);
  alert.review(status,r.rationale(),actor);
  audit.save(new ComplianceAudit("AML_ALERT",id.toString(),status,actor,r.rationale()));
  return view(alert);
 }
 @Transactional(readOnly=true)
 public List<ComplianceModels.AuditView> audit(String type,String id){
  return audit.findTop200ByTargetTypeAndTargetIdOrderByCreatedAtDesc(type,id).stream()
   .map(a->new ComplianceModels.AuditView(a.getTargetType(),a.getTargetId(),a.getAction(),
     a.getActorSubject(),a.getRationale(),a.getCreatedAt())).toList();
 }
 public ComplianceModels.ScreeningResult screen(ComplianceModels.ScreeningRequest r){
  // No sanctions/PEP data source is bundled. This endpoint deliberately creates a human-review signal only.
  return new ComplianceModels.ScreeningResult("NOT_CONNECTED",
    "No sanctions or PEP screening provider is configured; do not interpret this as a clear match result.",true);
 }
 @Transactional(readOnly=true)
 public List<ComplianceModels.FraudCaseView> caseQueue(){return cases.findTop200ByOrderByUpdatedAtDesc().stream().map(this::caseView).toList();}
 @Transactional(readOnly=true)
 public ComplianceModels.FraudCaseView caseFile(UUID id){return caseView(cases.findById(id).orElseThrow(()->new NoSuchElementException("Fraud case not found")));}
 @Transactional
 public ComplianceModels.FraudCaseView assignCase(UUID id,ComplianceModels.CaseAssign r,String actor){
  var c=cases.findById(id).orElseThrow(()->new NoSuchElementException("Fraud case not found"));
  c.assign(r.investigatorSubject());
  audit.save(new ComplianceAudit("FRAUD_CASE",id.toString(),"CASE_ASSIGNED",actor,"Assigned to "+r.investigatorSubject()));
  return caseView(c);
 }
 @Transactional
 public ComplianceModels.FraudCaseView updateCase(UUID id,ComplianceModels.CaseStatus r,String actor){
  var c=cases.findById(id).orElseThrow(()->new NoSuchElementException("Fraud case not found"));
  String status=r.status().toUpperCase(Locale.ROOT); c.transition(status);
  audit.save(new ComplianceAudit("FRAUD_CASE",id.toString(),"CASE_"+status,actor,r.rationale()));
  return caseView(c);
 }
 @Transactional
 public ComplianceModels.FraudCaseView addCaseNote(UUID id,ComplianceModels.CaseNoteCreate r,String actor){
  var c=cases.findById(id).orElseThrow(()->new NoSuchElementException("Fraud case not found"));
  String type=r.noteType().toUpperCase(Locale.ROOT);
  if(!Set.of("INVESTIGATION","EVIDENCE_REFERENCE","DECISION").contains(type))throw new IllegalArgumentException("Unsupported note type");
  caseNotes.save(new FraudCaseNote(id,actor,type,r.content()));
  audit.save(new ComplianceAudit("FRAUD_CASE",id.toString(),"CASE_NOTE_ADDED",actor,"Investigation note added: "+type));
  return caseView(c);
 }
 private ComplianceModels.FraudCaseView caseView(FraudCase c){
  var notes=caseNotes.findByCaseIdOrderByCreatedAtAsc(c.getId()).stream()
   .map(n->new ComplianceModels.CaseNoteView(n.getId(),n.getAuthor(),n.getNoteType(),n.getContent(),n.getCreatedAt())).toList();
  return new ComplianceModels.FraudCaseView(c.getId(),c.getAlertId(),c.getStatus(),c.getPriority(),c.getAssignedTo(),c.getCreatedAt(),c.getUpdatedAt(),notes);
 }
 private ComplianceModels.KycView view(KycProfile p){return new ComplianceModels.KycView(p.getCustomerId(),p.getLegalName(),
  p.getCountryCode(),p.getDateOfBirth(),p.getStatus(),p.getRiskRating(),p.getEvidenceReference(),
  p.getReviewedBy(),p.getReviewedAt(),p.getUpdatedAt());}
 private ComplianceModels.AlertView view(AmlAlert a){return new ComplianceModels.AlertView(a.getId(),a.getSourceEventId(),
  a.getCustomerId(),a.getTransactionId(),a.getAmountMinor(),a.getCurrency(),a.getRuleCodes(),a.getSeverity(),
  a.getStatus(),a.getRationale(),a.getCreatedAt(),a.getReviewedBy(),a.getReviewedAt());}
}
