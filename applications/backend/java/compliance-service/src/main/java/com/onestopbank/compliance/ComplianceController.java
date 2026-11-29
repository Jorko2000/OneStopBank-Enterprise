package com.onestopbank.compliance;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api/v1/compliance")
@PreAuthorize("hasAnyRole('COMPLIANCE_OFFICER','ADMINISTRATOR')")
public class ComplianceController {
 private final ComplianceApplicationService service;
 public ComplianceController(ComplianceApplicationService service){this.service=service;}
 @PostMapping("/kyc")
 public ComplianceModels.KycView createKyc(@Valid @RequestBody ComplianceModels.KycCreate request,JwtAuthenticationToken auth){
  return service.createKyc(request,auth.getToken().getSubject());
 }
 @GetMapping("/kyc")
 public List<ComplianceModels.KycView> kyc(){return service.kycProfiles();}
 @PostMapping("/kyc/{customerId}/review")
 public ComplianceModels.KycView reviewKyc(@PathVariable String customerId,
   @Valid @RequestBody ComplianceModels.KycReview request,JwtAuthenticationToken auth){
  return service.reviewKyc(customerId,request,auth.getToken().getSubject());
 }
 @PostMapping("/monitoring/transactions")
 public ComplianceModels.AlertView monitor(@Valid @RequestBody ComplianceModels.MonitorTransaction request){
  return service.monitor(request);
 }
 @GetMapping("/alerts")
 public List<ComplianceModels.AlertView> alerts(){return service.openAlerts();}
 @PostMapping("/alerts/{id}/review")
 public ComplianceModels.AlertView reviewAlert(@PathVariable UUID id,
   @Valid @RequestBody ComplianceModels.AlertReview request,JwtAuthenticationToken auth){
  return service.reviewAlert(id,request,auth.getToken().getSubject());
 }
 @GetMapping("/cases")
 public List<ComplianceModels.FraudCaseView> cases(){return service.caseQueue();}
 @GetMapping("/cases/{id}")
 public ComplianceModels.FraudCaseView caseFile(@PathVariable UUID id){return service.caseFile(id);}
 @PostMapping("/cases/{id}/assign")
 public ComplianceModels.FraudCaseView assignCase(@PathVariable UUID id,@Valid @RequestBody ComplianceModels.CaseAssign request,JwtAuthenticationToken auth){
  return service.assignCase(id,request,auth.getToken().getSubject());
 }
 @PostMapping("/cases/{id}/status")
 public ComplianceModels.FraudCaseView updateCase(@PathVariable UUID id,@Valid @RequestBody ComplianceModels.CaseStatus request,JwtAuthenticationToken auth){
  return service.updateCase(id,request,auth.getToken().getSubject());
 }
 @PostMapping("/cases/{id}/notes")
 public ComplianceModels.FraudCaseView addCaseNote(@PathVariable UUID id,@Valid @RequestBody ComplianceModels.CaseNoteCreate request,JwtAuthenticationToken auth){
  return service.addCaseNote(id,request,auth.getToken().getSubject());
 }
 @PostMapping("/graph-findings")
 public ComplianceModels.FraudCaseView ingestGraphFinding(@Valid @RequestBody ComplianceModels.GraphFindingIntake request,JwtAuthenticationToken auth){
  return service.ingestGraphFinding(request,auth.getToken().getSubject());
 }
 @PostMapping("/screening")
 public ComplianceModels.ScreeningResult screen(@Valid @RequestBody ComplianceModels.ScreeningRequest request){
  return service.screen(request);
 }
 @PostMapping("/sar")
 public ComplianceModels.SarView createSar(@Valid @RequestBody ComplianceModels.SarCreate request,JwtAuthenticationToken auth){
  return service.createSar(request,auth.getToken().getSubject());
 }
 @GetMapping("/sar")
 public List<ComplianceModels.SarView> sarQueue(){return service.sarQueue();}
 @PostMapping("/sar/{id}/review")
 public ComplianceModels.SarView reviewSar(@PathVariable UUID id,
   @Valid @RequestBody ComplianceModels.SarReview request,JwtAuthenticationToken auth){
  return service.reviewSar(id,request,auth.getToken().getSubject());
 }
 @GetMapping("/audit/{type}/{id}")
 public List<ComplianceModels.AuditView> audit(@PathVariable String type,@PathVariable String id){
  return service.audit(type,id);
 }
}
