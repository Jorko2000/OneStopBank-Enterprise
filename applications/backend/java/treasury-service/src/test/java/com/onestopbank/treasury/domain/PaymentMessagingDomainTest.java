package com.onestopbank.treasury.domain;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class PaymentMessagingDomainTest {
 @Test void acceptsValidPaymentInstruction() {
  var p = new PaymentInstruction(UUID.randomUUID(), "PI-100", "ACC-1", "ACC-2", "AAAABBCCXXX", "DDDDEEFFXXX", "EUR", 12500, "Invoice 42", Instant.parse("2026-11-30T10:00:00Z"), Instant.now());
  assertEquals(12500, p.amountMinor());
 }
 @Test void rejectsSameDebtorAndCreditor() {
  assertThrows(IllegalArgumentException.class, () -> new PaymentInstruction(UUID.randomUUID(), "PI-101", "ACC-1", "ACC-1", "AAAABBCCXXX", "DDDDEEFFXXX", "EUR", 100, null, Instant.now(), Instant.now()));
 }
 @Test void allowsOnlyLegalLifecycleTransitions() {
  assertEquals(PaymentMessage.MessageStatus.VALIDATED, PaymentLifecycle.transition(PaymentMessage.MessageStatus.DRAFT, PaymentMessage.MessageStatus.VALIDATED));
  assertThrows(IllegalStateException.class, () -> PaymentLifecycle.transition(PaymentMessage.MessageStatus.DRAFT, PaymentMessage.MessageStatus.SENT));
  assertThrows(IllegalStateException.class, () -> PaymentLifecycle.transition(PaymentMessage.MessageStatus.ACKNOWLEDGED, PaymentMessage.MessageStatus.SENT));
 }
 @Test void reconciliationClassifiesOutcomes() {
  assertEquals(SettlementReconciliation.Status.MATCHED, SettlementReconciliation.determine(1000, 1000, false));
  assertEquals(SettlementReconciliation.Status.AMOUNT_MISMATCH, SettlementReconciliation.determine(1000, 999, false));
  assertEquals(SettlementReconciliation.Status.MISSING_SETTLEMENT, SettlementReconciliation.determine(1000, 0, false));
  assertEquals(SettlementReconciliation.Status.DUPLICATE_REFERENCE, SettlementReconciliation.determine(1000, 1000, true));
 }
 @Test void rejectsNonSha256MessageHash() {
  assertThrows(IllegalArgumentException.class, () -> new PaymentMessage(UUID.randomUUID(), UUID.randomUUID(), PaymentMessage.MessageType.CUSTOMER_CREDIT_TRANSFER, "MSG-1", "ISO20022_PACS008", "not-a-hash", PaymentMessage.MessageStatus.DRAFT, Instant.now()));
 }
}
