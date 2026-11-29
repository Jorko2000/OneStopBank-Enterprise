package com.onestopbank.transaction.application;

import com.onestopbank.transaction.api.TransferModels.*;
import com.onestopbank.transaction.domain.*;
import com.onestopbank.transaction.integration.*;
import com.onestopbank.transaction.repository.TransferRepository;
import com.onestopbank.transaction.repository.TransferReviewAuditRepository;
import com.onestopbank.transaction.domain.TransferReviewAudit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.onestopbank.transaction.api.OperationsModels.ReviewItem;

@Service
public class TransferApplicationService {
    private final TransferRepository repository;
    private final RiskClient riskClient;
    private final LedgerClient ledgerClient;
    private final TransferReviewAuditRepository reviewAudit;
    private final RiskDecisionRecorder riskDecisionRecorder;
    private final com.onestopbank.transaction.repository.RiskDecisionAuditRepository riskAudit;

    public TransferApplicationService(TransferRepository repository,
                                      RiskClient riskClient,
                                      LedgerClient ledgerClient,
                                      TransferReviewAuditRepository reviewAudit,
                                      RiskDecisionRecorder riskDecisionRecorder,
                                      com.onestopbank.transaction.repository.RiskDecisionAuditRepository riskAudit) {
        this.repository = repository;
        this.riskClient = riskClient;
        this.ledgerClient = ledgerClient;
        this.reviewAudit = reviewAudit;
        this.riskDecisionRecorder = riskDecisionRecorder;
        this.riskAudit = riskAudit;
    }

    public TransferResponse initiate(String idempotencyKey, CreateTransferRequest request, String customerId, String bearerToken) {
        validate(idempotencyKey, request);
        LedgerClient.AccountResult sourceAccount = ledgerClient.getAccount(request.sourceAccountId(), bearerToken);
        if (sourceAccount == null || !sourceAccount.customerId().equals(customerId)) {
            throw new org.springframework.security.access.AccessDeniedException("Source account does not belong to the authenticated customer");
        }
        if (!"ACTIVE".equals(sourceAccount.status()) || !sourceAccount.currency().equalsIgnoreCase(request.currency())) {
            throw new IllegalArgumentException("Source account is not active or currency does not match");
        }

        var existing = repository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            Transfer transfer = existing.get();
            ensureSameRequest(transfer, request);
            return response(transfer, true);
        }

        Transfer transfer = new Transfer(idempotencyKey, customerId, request.sourceAccountId(),
                request.destinationAccountId(), request.amountMinor(),
                request.currency().toUpperCase(Locale.ROOT),
                request.reference() == null || request.reference().isBlank()
                        ? "CUSTOMER_TRANSFER" : request.reference().trim());

        // Persist the intent before calling other services. A future worker can resume
        // non-terminal states after process restart; this starter runs the flow inline.
        transfer.transition(TransactionStatus.VALIDATING);
        repository.saveAndFlush(transfer);

        try {
            transfer.transition(TransactionStatus.RISK_REVIEW);
            RiskClient.RiskResult risk = riskClient.evaluate(new RiskClient.RiskRequest(
                    transfer.getId().toString(), customerId,
                    transfer.getAmountMinor(), transfer.getCurrency(), request.deviceId()));
            if (risk == null) throw new IllegalStateException("Risk service returned an empty response");
            transfer.recordRisk(risk.decision(), risk.riskScore());
            riskDecisionRecorder.record(transfer.getId(), risk);

            if ("MANUAL_REVIEW".equals(risk.decision())) {
                transfer.transition(TransactionStatus.MANUAL_REVIEW);
                return response(save(transfer), false);
            }
            if ("REJECT".equals(risk.decision()) || "REJECTED".equals(risk.decision())) {
                transfer.transition(TransactionStatus.REJECTED);
                return response(save(transfer), false);
            }
            if (!"APPROVE".equals(risk.decision()) && !"STEP_UP_AUTH".equals(risk.decision())) {
                throw new IllegalStateException("Unsupported risk decision: " + risk.decision());
            }
            if ("STEP_UP_AUTH".equals(risk.decision())) {
                transfer.transition(TransactionStatus.MANUAL_REVIEW);
                return response(save(transfer), false);
            }

            transfer.transition(TransactionStatus.APPROVED);
            save(transfer);

            LedgerClient.LedgerResult ledger = ledgerClient.postTransfer(idempotencyKey,
                    new LedgerClient.LedgerTransfer(transfer.getSourceAccountId(),
                            transfer.getDestinationAccountId(), transfer.getAmountMinor(),
                            transfer.getCurrency(), transfer.getReference()), bearerToken);
            if (ledger == null || ledger.transactionId() == null) {
                throw new IllegalStateException("Ledger service returned an invalid response");
            }

            transfer.transition(TransactionStatus.POSTED);
            transfer.recordLedgerPosting(ledger.transactionId());
            transfer.transition(TransactionStatus.COMPLETED);
            return response(save(transfer), false);
        } catch (RuntimeException exception) {
            // If the ledger committed but its response was lost, do not blindly mark
            // the transaction failed. Keep APPROVED for idempotent reconciliation/retry.
            if (transfer.getStatus() == TransactionStatus.APPROVED) {
                return response(save(transfer), false);
            }
            throw exception;
        }
    }


    /**
     * Replays an approved transfer after an interrupted orchestration attempt.
     * Ledger idempotency is the final duplicate-posting safety boundary.
     */
    public TransferResponse recoverApproved(UUID id, String bearerToken) {
        Transfer transfer = repository.findById(id)
                .orElseThrow(() -> new TransferNotFoundException("Transaction not found"));
        if (transfer.getStatus() == TransactionStatus.COMPLETED) {
            return response(transfer, true);
        }
        if (transfer.getStatus() != TransactionStatus.APPROVED) {
            throw new IllegalStateException("Only APPROVED transfers can be recovered");
        }
        LedgerClient.LedgerResult ledger = ledgerClient.postTransfer(
                transfer.getIdempotencyKey(),
                new LedgerClient.LedgerTransfer(transfer.getSourceAccountId(),
                        transfer.getDestinationAccountId(), transfer.getAmountMinor(),
                        transfer.getCurrency(), transfer.getReference()), bearerToken);
        if (ledger == null || ledger.transactionId() == null) {
            throw new IllegalStateException("Ledger service returned an invalid response");
        }
        transfer.transition(TransactionStatus.POSTED);
        transfer.recordLedgerPosting(ledger.transactionId());
        transfer.transition(TransactionStatus.COMPLETED);
        Transfer completed = repository.save(transfer);
        reviewAudit.save(new TransferReviewAudit(completed.getId(), "operator-recovery",
                "RECOVERY_POSTED", "Approved transfer replayed through idempotent ledger API"));
        return response(completed, false);
    }

    @Transactional(readOnly = true)
    public com.onestopbank.transaction.api.OperationsModels.RiskAnalytics getRiskAnalytics() {
        java.time.Instant since = java.time.Instant.now().minus(java.time.Duration.ofHours(24));
        var decisions = riskAudit.findByEvaluatedAtAfterOrderByEvaluatedAtAsc(since);
        long manual = decisions.stream().filter(a -> "MANUAL_REVIEW".equals(a.getDecision())).count();
        long stepUp = decisions.stream().filter(a -> "STEP_UP_AUTH".equals(a.getDecision())).count();
        long rejected = decisions.stream().filter(a -> "REJECT".equals(a.getDecision()) || "REJECTED".equals(a.getDecision())).count();
        double average = decisions.isEmpty() ? 0.0 :
                decisions.stream().mapToInt(com.onestopbank.transaction.domain.RiskDecisionAudit::getRiskScore).average().orElse(0.0);
        var buckets = java.util.List.of(
                new com.onestopbank.transaction.api.OperationsModels.RiskScoreBucket("0–19", decisions.stream().filter(a -> a.getRiskScore() < 20).count()),
                new com.onestopbank.transaction.api.OperationsModels.RiskScoreBucket("20–39", decisions.stream().filter(a -> a.getRiskScore() >= 20 && a.getRiskScore() < 40).count()),
                new com.onestopbank.transaction.api.OperationsModels.RiskScoreBucket("40–59", decisions.stream().filter(a -> a.getRiskScore() >= 40 && a.getRiskScore() < 60).count()),
                new com.onestopbank.transaction.api.OperationsModels.RiskScoreBucket("60–79", decisions.stream().filter(a -> a.getRiskScore() >= 60 && a.getRiskScore() < 80).count()),
                new com.onestopbank.transaction.api.OperationsModels.RiskScoreBucket("80–100", decisions.stream().filter(a -> a.getRiskScore() >= 80).count()));
        var distribution = decisions.stream().collect(java.util.stream.Collectors.groupingBy(
                com.onestopbank.transaction.domain.RiskDecisionAudit::getDecision,
                java.util.stream.Collectors.counting())).entrySet().stream()
                .map(e -> new com.onestopbank.transaction.api.OperationsModels.RiskDecisionCount(e.getKey(), e.getValue())).toList();
        return new com.onestopbank.transaction.api.OperationsModels.RiskAnalytics(
                decisions.size(), manual, stepUp, rejected, Math.round(average * 100.0) / 100.0,
                buckets, distribution);
    }

    @Transactional(readOnly = true)
    public com.onestopbank.transaction.api.OperationsModels.RiskCaseFile getRiskCaseFile(UUID id) {
        Transfer transfer = repository.findById(id)
                .orElseThrow(() -> new TransferNotFoundException("Transaction not found"));
        var riskHistory = riskAudit.findByTransferIdOrderByEvaluatedAtAsc(id).stream()
                .map(a -> new com.onestopbank.transaction.api.OperationsModels.RiskDecisionItem(
                        a.getDecision(), a.getRiskScore(), a.getReasonCodes(), a.getModelVersion(),
                        a.getPolicyVersion(), a.getEvaluatedAt())).toList();
        var actions = reviewAudit.findByTransferIdOrderByCreatedAtAsc(id).stream()
                .map(a -> new com.onestopbank.transaction.api.OperationsModels.ReviewAuditItem(
                        a.getActorSubject(), a.getDecision(), a.getReason(), a.getCreatedAt())).toList();
        ReviewItem item = new ReviewItem(transfer.getId(), transfer.getCustomerId(),
                transfer.getSourceAccountId(), transfer.getDestinationAccountId(),
                transfer.getAmountMinor(), transfer.getCurrency(), transfer.getReference(),
                transfer.getStatus(), transfer.getRiskDecision(), transfer.getRiskScore(),
                transfer.getCreatedAt(), transfer.getUpdatedAt(), transfer.getReviewReason());
        return new com.onestopbank.transaction.api.OperationsModels.RiskCaseFile(item, riskHistory, actions);
    }

    @Transactional(readOnly = true)
    public Page<ReviewItem> getApprovedRecoveryQueue(Pageable pageable) {
        return repository.findByStatusOrderByCreatedAtAsc(TransactionStatus.APPROVED, pageable)
                .map(t -> new ReviewItem(t.getId(), t.getCustomerId(), t.getSourceAccountId(),
                        t.getDestinationAccountId(), t.getAmountMinor(), t.getCurrency(), t.getReference(),
                        t.getStatus(), t.getRiskDecision(), t.getRiskScore(), t.getCreatedAt(),
                        t.getUpdatedAt(), t.getReviewReason()));
    }

    @Transactional(readOnly = true)
    public Page<ReviewItem> getManualReviewQueue(Pageable pageable) {
        return repository.findByStatusOrderByCreatedAtAsc(TransactionStatus.MANUAL_REVIEW, pageable)
                .map(t -> new ReviewItem(t.getId(), t.getCustomerId(), t.getSourceAccountId(),
                        t.getDestinationAccountId(), t.getAmountMinor(), t.getCurrency(), t.getReference(),
                        t.getStatus(), t.getRiskDecision(), t.getRiskScore(), t.getCreatedAt(),
                        t.getUpdatedAt(), t.getReviewReason()));
    }

    @Transactional
    public ReviewItem review(UUID id, String decision, String reason, String reviewer) {
        Transfer transfer = repository.findById(id)
                .orElseThrow(() -> new TransferNotFoundException("Transaction not found"));
        transfer.review(decision, reason, reviewer);
        Transfer saved = repository.save(transfer);
        reviewAudit.save(new TransferReviewAudit(saved.getId(), reviewer,
                decision.toUpperCase(Locale.ROOT), reason.trim()));
        return new ReviewItem(saved.getId(), saved.getCustomerId(), saved.getSourceAccountId(),
                saved.getDestinationAccountId(), saved.getAmountMinor(), saved.getCurrency(),
                saved.getReference(), saved.getStatus(), saved.getRiskDecision(), saved.getRiskScore(),
                saved.getCreatedAt(), saved.getUpdatedAt(), saved.getReviewReason());
    }

    @Transactional(readOnly = true)
    public TransferResponse get(UUID id, String customerId) {
        Transfer transfer = repository.findById(id)
                .orElseThrow(() -> new TransferNotFoundException("Transaction not found"));
        if (!transfer.getCustomerId().equals(customerId)) {
            throw new org.springframework.security.access.AccessDeniedException("Transaction does not belong to the authenticated customer");
        }
        return response(transfer, false);
    }

    @Transactional
    protected Transfer save(Transfer transfer) {
        return repository.save(transfer);
    }

    private void validate(String key, CreateTransferRequest request) {
        if (key == null || key.isBlank() || key.length() > 120) {
            throw new IllegalArgumentException("A valid Idempotency-Key header is required");
        }
        if (request.sourceAccountId().equals(request.destinationAccountId())) {
            throw new IllegalArgumentException("Source and destination accounts must differ");
        }
    }

    private void ensureSameRequest(Transfer existing, CreateTransferRequest request) {
        String currency = request.currency().toUpperCase(Locale.ROOT);
        String reference = request.reference() == null || request.reference().isBlank()
                ? "CUSTOMER_TRANSFER" : request.reference().trim();
        if (!existing.getSourceAccountId().equals(request.sourceAccountId())
                || !existing.getDestinationAccountId().equals(request.destinationAccountId())
                || existing.getAmountMinor() != request.amountMinor()
                || !existing.getCurrency().equals(currency)
                || !existing.getReference().equals(reference)) {
            throw new IllegalArgumentException("Idempotency key was reused with different request data");
        }
    }

    private TransferResponse response(Transfer t, boolean replayed) {
        return new TransferResponse(t.getId(), t.getStatus().name(), t.getRiskDecision(),
                t.getRiskScore(), t.getLedgerTransactionId(), t.getFailureReason(),
                t.getCreatedAt(), t.getUpdatedAt(), replayed);
    }
}
