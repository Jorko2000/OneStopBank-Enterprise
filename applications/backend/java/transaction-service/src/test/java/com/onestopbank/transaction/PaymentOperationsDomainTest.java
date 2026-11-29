package com.onestopbank.transaction;
import static org.junit.jupiter.api.Assertions.*;
import java.time.Instant; import java.util.UUID;
import org.junit.jupiter.api.Test;
import com.onestopbank.transaction.operations.OperationalPayment;
class PaymentOperationsDomainTest {
 @Test void replayMovesOnlyEligiblePaymentToRetryQueue(){
  var p=new OperationalPayment(UUID.randomUUID(),"PAY-001",1200,"EUR","FAILED",Instant.parse("2026-01-01T00:00:00Z"));
  p.queueReplay(Instant.parse("2026-01-01T00:01:00Z")); assertEquals("RETRY_QUEUED",p.getStatus());
 }
 @Test void settledPaymentCannotBeReplayed(){
  var p=new OperationalPayment(UUID.randomUUID(),"PAY-002",1200,"EUR","SETTLED",Instant.now());
  assertThrows(IllegalStateException.class,()->p.queueReplay(Instant.now()));
 }
 @Test void invalidPaymentProjectionIsRejected(){
  assertThrows(IllegalArgumentException.class,()->new OperationalPayment(UUID.randomUUID(),"PAY-003",0,"EUR","FAILED",Instant.now()));
 }
}
