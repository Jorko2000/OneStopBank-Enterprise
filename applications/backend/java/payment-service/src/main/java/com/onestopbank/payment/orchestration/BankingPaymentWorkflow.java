package com.onestopbank.payment.orchestration;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Coordinates service ports for a transfer. Adapters own network calls and durable transactions. */
public final class BankingPaymentWorkflow {
    public enum Status { ACCEPTED, REJECTED, FAILED_RETRYABLE, SETTLED, COMPENSATION_REQUIRED }
    public enum FraudDecision { APPROVE, REVIEW, DECLINE }
    public enum ComplianceDecision { CLEAR, REVIEW, BLOCK }
    public record Transfer(UUID paymentId, String idempotencyKey, String customerId,
            String sourceAccountId, String beneficiaryAccountId, String currency, long amountMinor,
            String reference) {
        public Transfer {
            Objects.requireNonNull(paymentId); Objects.requireNonNull(idempotencyKey);
            if (idempotencyKey.isBlank() || customerId == null || customerId.isBlank()
                    || sourceAccountId == null || sourceAccountId.isBlank()
                    || beneficiaryAccountId == null || beneficiaryAccountId.isBlank()
                    || currency == null || !currency.matches("[A-Z]{3}") || amountMinor <= 0)
                throw new IllegalArgumentException("invalid transfer details");
            if (sourceAccountId.equals(beneficiaryAccountId)) throw new IllegalArgumentException("source and beneficiary accounts must differ");
        }
    }
    public record Result(UUID paymentId, Status status, String reason, Instant completedAt, List<String> completedSteps) {}
    public interface Idempotency { Result find(String key, String fingerprint); void save(String key, String fingerprint, Result result); }
    public interface Accounts { void validateTransfer(Transfer transfer); }
    public interface Fraud { FraudDecision assess(Transfer transfer); }
    public interface Compliance { ComplianceDecision screen(Transfer transfer); }
    public interface Ledger { String reserve(Transfer transfer); void postTransfer(Transfer transfer, String reservationId); void release(String reservationId); }
    public interface Payments { void execute(Transfer transfer); }
    public interface Events { void publish(String eventType, Transfer transfer, String reason); }
    public interface Notifications { void notifyCustomer(Transfer transfer, Status status); }

    private final Idempotency idempotency; private final Accounts accounts; private final Fraud fraud;
    private final Compliance compliance; private final Ledger ledger; private final Payments payments;
    private final Events events; private final Notifications notifications;
    public BankingPaymentWorkflow(Idempotency idempotency, Accounts accounts, Fraud fraud,
            Compliance compliance, Ledger ledger, Payments payments, Events events, Notifications notifications) {
        this.idempotency=Objects.requireNonNull(idempotency); this.accounts=Objects.requireNonNull(accounts);
        this.fraud=Objects.requireNonNull(fraud); this.compliance=Objects.requireNonNull(compliance);
        this.ledger=Objects.requireNonNull(ledger); this.payments=Objects.requireNonNull(payments);
        this.events=Objects.requireNonNull(events); this.notifications=Objects.requireNonNull(notifications);
    }
    public Result execute(Transfer t) {
        String fingerprint = fingerprint(t);
        Result prior = idempotency.find(t.idempotencyKey(), fingerprint);
        if (prior != null) return prior;
        List<String> steps = new java.util.ArrayList<>(); String reservation = null;
        try {
            accounts.validateTransfer(t); steps.add("ACCOUNT_VALIDATED");
            FraudDecision f = fraud.assess(t);
            if (f != FraudDecision.APPROVE) return persist(t, fingerprint, result(t, Status.REJECTED, "FRAUD_"+f, steps));
            steps.add("FRAUD_APPROVED");
            ComplianceDecision c = compliance.screen(t);
            if (c != ComplianceDecision.CLEAR) return persist(t, fingerprint, result(t, Status.REJECTED, "COMPLIANCE_"+c, steps));
            steps.add("COMPLIANCE_CLEARED");
            reservation = ledger.reserve(t); steps.add("FUNDS_RESERVED");
            payments.execute(t); steps.add("PAYMENT_EXECUTED");
            ledger.postTransfer(t, reservation); steps.add("LEDGER_POSTED");
            events.publish("PAYMENT_SETTLED", t, ""); steps.add("SETTLEMENT_EVENT_PUBLISHED");
            notifications.notifyCustomer(t, Status.SETTLED); steps.add("CUSTOMER_NOTIFIED");
            return persist(t, fingerprint, result(t, Status.SETTLED, "", steps));
        } catch (RuntimeException failure) {
            if (reservation != null && !steps.contains("LEDGER_POSTED")) {
                try { ledger.release(reservation); steps.add("RESERVATION_RELEASED"); }
                catch (RuntimeException compensationFailure) {
                    steps.add("COMPENSATION_FAILED");
                    return persist(t, fingerprint, result(t, Status.COMPENSATION_REQUIRED, "COMPENSATION_FAILED", steps));
                }
            }
            Status status = reservation == null ? Status.FAILED_RETRYABLE : Status.COMPENSATION_REQUIRED;
            return persist(t, fingerprint, result(t, status, failure.getClass().getSimpleName(), steps));
        }
    }
    private Result persist(Transfer t, String fp, Result result) { idempotency.save(t.idempotencyKey(), fp, result); return result; }
    private static Result result(Transfer t, Status s, String reason, List<String> steps) {
        return new Result(t.paymentId(), s, reason, Instant.now(), List.copyOf(steps));
    }
    private static String fingerprint(Transfer t) {
        try {
            var bytes = java.security.MessageDigest.getInstance("SHA-256").digest((t.customerId()+"|"+t.sourceAccountId()+"|"+t.beneficiaryAccountId()+"|"+t.currency()+"|"+t.amountMinor()+"|"+Objects.toString(t.reference(),"")).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(bytes);
        } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
