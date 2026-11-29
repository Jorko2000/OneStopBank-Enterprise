package com.onestopbank.transaction.operations;

import jakarta.validation.Valid; import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.*; import org.springframework.data.jpa.domain.Specification; import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize; import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional; import org.springframework.web.bind.annotation.*;
import java.time.Instant; import java.util.*;

@RestController @RequestMapping("/api/v1/operations/payment-operations")
@PreAuthorize("hasAnyRole('ADMINISTRATOR','OPERATIONS_ANALYST','COMPLIANCE_OFFICER')")
public class PaymentOperationsController {
 private final OperationalPaymentRepository payments; private final PaymentOperationsAuditRepository audits; private final PaymentOperationsOutboxRepository outbox;
 public PaymentOperationsController(OperationalPaymentRepository p,PaymentOperationsAuditRepository a,PaymentOperationsOutboxRepository o){payments=p;audits=a;outbox=o;}
 public record ReplayRequest(@NotBlank String reason,@NotNull Long expectedVersion){}
 public record PaymentView(UUID paymentId,String reference,long amountMinor,String currency,String status,Instant createdAt,Instant updatedAt,long version){}
 public record AuditView(String eventType,Instant occurredAt,String actor,String description){}
 public record Detail(UUID paymentId,String reference,long amountMinor,String currency,String status,Instant createdAt,long version,List<AuditView> events){}
 @GetMapping public Page<PaymentView> list(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size,@RequestParam(required=false) String status,@RequestParam(required=false) String search){
  if(page<0||size<1||size>200) throw new IllegalArgumentException("invalid pagination");
  Specification<OperationalPayment> spec=(root,q,cb)->cb.conjunction();
  if(status!=null&&!status.isBlank()) spec=spec.and((r,q,cb)->cb.equal(r.get("status"),status));
  if(search!=null&&!search.isBlank()){String term="%"+search.toLowerCase(Locale.ROOT)+"%";spec=spec.and((r,q,cb)->cb.or(cb.like(cb.lower(r.get("paymentReference")),term),cb.like(cb.lower(r.get("paymentId").as(String.class)),term)));}
  return payments.findAll(spec,PageRequest.of(page,size,Sort.by(Sort.Direction.DESC,"createdAt"))).map(this::view);
 }
 @GetMapping("/summary") public Map<String,Object> summary(){List<OperationalPayment> all=payments.findAll();long failed=all.stream().filter(p->"FAILED".equals(p.getStatus())).count();long inProgress=all.stream().filter(p->Set.of("CREATED","RESERVED","DISPATCHED","RETRY_QUEUED").contains(p.getStatus())).count();long overdue=all.stream().filter(p->!Set.of("SETTLED","CANCELLED","REJECTED").contains(p.getStatus())&&p.getCreatedAt().isBefore(Instant.now().minusSeconds(900))).count();return Map.of("total",all.size(),"inProgress",inProgress,"failed",failed,"overdue",overdue);}
 @GetMapping("/{paymentId}") public Detail detail(@PathVariable UUID paymentId){OperationalPayment p=payments.findById(paymentId).orElseThrow(()->new NoSuchElementException("payment not found"));return new Detail(p.getPaymentId(),p.getPaymentReference(),p.getAmountMinor(),p.getCurrency(),p.getStatus(),p.getCreatedAt(),p.getVersion(),audits.findTop100ByPaymentIdOrderByOccurredAtDesc(paymentId).stream().map(a->new AuditView(a.action(),a.occurredAt(),a.actorId(),a.reason())).toList());}
 @PostMapping("/{paymentId}/replay") @PreAuthorize("hasAnyRole('ADMINISTRATOR','OPERATIONS_ANALYST')") @Transactional public ResponseEntity<PaymentView> replay(@PathVariable UUID paymentId,@Valid @RequestBody ReplayRequest request,Authentication auth){
  OperationalPayment p=payments.findById(paymentId).orElseThrow(()->new NoSuchElementException("payment not found"));
  if(p.getVersion()!=request.expectedVersion()) return ResponseEntity.status(HttpStatus.CONFLICT).build();
  Instant now=Instant.now();p.queueReplay(now);payments.saveAndFlush(p);String actor=auth==null?"unknown":auth.getName();
  audits.save(new PaymentOperationsAudit(paymentId,actor,"MANUAL_REPLAY_REQUESTED",request.reason().trim(),now));
  outbox.save(new PaymentOperationsOutbox(paymentId,"PAYMENT_REPLAY_REQUESTED","{\"paymentId\":\""+paymentId+"\",\"requestedBy\":\""+actor.replace("\\","\\\\").replace("\"","\\\"")+"\"}",now));
  return ResponseEntity.accepted().body(view(p));
 }
 private PaymentView view(OperationalPayment p){return new PaymentView(p.getPaymentId(),p.getPaymentReference(),p.getAmountMinor(),p.getCurrency(),p.getStatus(),p.getCreatedAt(),p.getUpdatedAt(),p.getVersion());}
}
