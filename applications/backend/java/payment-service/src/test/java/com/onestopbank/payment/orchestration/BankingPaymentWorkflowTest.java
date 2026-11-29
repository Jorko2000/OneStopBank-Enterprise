package com.onestopbank.payment.orchestration;

import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class BankingPaymentWorkflowTest {
 static class Harness implements BankingPaymentWorkflow.Idempotency, BankingPaymentWorkflow.Accounts,
   BankingPaymentWorkflow.Fraud, BankingPaymentWorkflow.Compliance, BankingPaymentWorkflow.Ledger,
   BankingPaymentWorkflow.Payments, BankingPaymentWorkflow.Events, BankingPaymentWorkflow.Notifications {
  Map<String,BankingPaymentWorkflow.Result> results=new HashMap<>(); String fp; int reserve,release,post,execute,notify; boolean failPayment,failRelease;
  public BankingPaymentWorkflow.Result find(String k,String f){ if(fp!=null&&!fp.equals(f)) throw new IllegalStateException("IDEMPOTENCY_CONFLICT"); return results.get(k); }
  public void save(String k,String f,BankingPaymentWorkflow.Result r){fp=f;results.put(k,r);} public void validateTransfer(BankingPaymentWorkflow.Transfer t){}
  public BankingPaymentWorkflow.FraudDecision assess(BankingPaymentWorkflow.Transfer t){return BankingPaymentWorkflow.FraudDecision.APPROVE;}
  public BankingPaymentWorkflow.ComplianceDecision screen(BankingPaymentWorkflow.Transfer t){return BankingPaymentWorkflow.ComplianceDecision.CLEAR;}
  public String reserve(BankingPaymentWorkflow.Transfer t){reserve++;return "r-1";} public void postTransfer(BankingPaymentWorkflow.Transfer t,String r){post++;}
  public void release(String r){release++;if(failRelease)throw new IllegalStateException();} public void execute(BankingPaymentWorkflow.Transfer t){execute++;if(failPayment)throw new IllegalStateException("gateway unavailable");}
  public void publish(String e,BankingPaymentWorkflow.Transfer t,String r){} public void notifyCustomer(BankingPaymentWorkflow.Transfer t,BankingPaymentWorkflow.Status s){notify++;}
  BankingPaymentWorkflow workflow(){return new BankingPaymentWorkflow(this,this,this,this,this,this,this,this);}
 }
 BankingPaymentWorkflow.Transfer transfer(){return new BankingPaymentWorkflow.Transfer(UUID.randomUUID(),"idem-1","c-1","a-1","a-2","EUR",1200,"invoice-9");}
 @Test void completesAllStepsAndPostsLedger(){var h=new Harness();var r=h.workflow().execute(transfer());assertEquals(BankingPaymentWorkflow.Status.SETTLED,r.status());assertEquals(1,h.post);assertEquals(1,h.notify);}
 @Test void retryReturnsPriorResultWithoutExecutingAgain(){var h=new Harness();var t=transfer();var w=h.workflow();var first=w.execute(t);var second=w.execute(t);assertEquals(first,second);assertEquals(1,h.execute);}
 @Test void gatewayFailureReleasesReservation(){var h=new Harness();h.failPayment=true;var r=h.workflow().execute(transfer());assertEquals(BankingPaymentWorkflow.Status.COMPENSATION_REQUIRED,r.status());assertEquals(1,h.release);}
 @Test void failedCompensationIsExplicit(){var h=new Harness();h.failPayment=true;h.failRelease=true;var r=h.workflow().execute(transfer());assertEquals(BankingPaymentWorkflow.Status.COMPENSATION_REQUIRED,r.status());assertTrue(r.completedSteps().contains("COMPENSATION_FAILED"));}
 @Test void fraudReviewStopsBeforeReservation(){var h=new Harness(){public BankingPaymentWorkflow.FraudDecision assess(BankingPaymentWorkflow.Transfer t){return BankingPaymentWorkflow.FraudDecision.REVIEW;}};var r=h.workflow().execute(transfer());assertEquals(BankingPaymentWorkflow.Status.REJECTED,r.status());assertEquals(0,h.reserve);}
 @Test void complianceBlockStopsBeforeReservation(){var h=new Harness(){public BankingPaymentWorkflow.ComplianceDecision screen(BankingPaymentWorkflow.Transfer t){return BankingPaymentWorkflow.ComplianceDecision.BLOCK;}};var r=h.workflow().execute(transfer());assertEquals(BankingPaymentWorkflow.Status.REJECTED,r.status());assertEquals(0,h.reserve);}
}
