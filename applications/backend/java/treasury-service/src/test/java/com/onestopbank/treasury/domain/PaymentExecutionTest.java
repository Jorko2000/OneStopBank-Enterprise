package com.onestopbank.treasury.domain;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentExecutionTest {
 private final Instant now = Instant.parse("2026-02-01T10:00:00Z");
 @Test void executionTransitionsAreVersioned() {
  var e = new PaymentExecution(UUID.randomUUID(), UUID.randomUUID(), "idem-1", ExecutionState.CREATED, 0, now, now, null);
  var reserved = e.transition(ExecutionState.RESERVED, now.plusSeconds(1), null);
  var sent = reserved.transition(ExecutionState.DISPATCHED, now.plusSeconds(2), null);
  assertEquals(2, sent.version()); assertEquals(ExecutionState.DISPATCHED, sent.state());
 }
 @Test void failedExecutionRequiresReasonAndCannotSettle() {
  assertThrows(IllegalArgumentException.class, () -> new PaymentExecution(UUID.randomUUID(),UUID.randomUUID(),"k",ExecutionState.FAILED,0,now,now,null));
  var e = new PaymentExecution(UUID.randomUUID(),UUID.randomUUID(),"k",ExecutionState.CREATED,0,now,now,null);
  assertThrows(IllegalStateException.class, () -> e.transition(ExecutionState.SETTLED,now.plusSeconds(1),null));
 }
 @Test void idempotencyRejectsDifferentPayload() {
  var record = new ExecutionIdempotency("same-key","sha256:abc",UUID.randomUUID());
  record.assertSameRequest("sha256:abc");
  assertThrows(IllegalStateException.class, () -> record.assertSameRequest("sha256:xyz"));
 }
 @Test void sagaCompensatesInReverseOrder() {
  var a = new SagaStep("reserve","reserve-funds","release-funds",SagaStep.Status.PENDING,now,null).complete(now.plusSeconds(1));
  var b = new SagaStep("dispatch","send-payment","cancel-payment",SagaStep.Status.PENDING,now,null).complete(now.plusSeconds(2));
  assertEquals(List.of("dispatch","reserve"), PaymentSaga.compensationPlan(List.of(a,b)).stream().map(SagaStep::name).toList());
 }
 @Test void compensationMustFollowCompletion() {
  var pending = new SagaStep("reserve","reserve","release",SagaStep.Status.PENDING,now,null);
  assertThrows(IllegalStateException.class, () -> pending.requireCompensation(now.plusSeconds(1),"FAIL"));
 }
}
