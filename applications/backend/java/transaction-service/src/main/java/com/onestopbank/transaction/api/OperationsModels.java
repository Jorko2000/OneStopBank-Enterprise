package com.onestopbank.transaction.api;

import com.onestopbank.transaction.domain.TransactionStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class OperationsModels {
    private OperationsModels() {}
    public record ReviewRequest(String decision, String reason) {}
    public record ReviewItem(UUID transactionId, String customerId, UUID sourceAccountId,
            UUID destinationAccountId, long amountMinor, String currency, String reference,
            TransactionStatus status, String riskDecision, Integer riskScore,
            Instant createdAt, Instant updatedAt, String reviewReason) {}
    public record RiskDecisionItem(String decision, int riskScore, String reasonCodes,
            String modelVersion, String policyVersion, Instant evaluatedAt) {}
    public record RiskCaseFile(ReviewItem transfer, List<RiskDecisionItem> riskHistory,
            List<ReviewAuditItem> analystActions) {}
    public record RiskAnalytics(long decisionsLast24Hours, long manualReviews,
            long stepUpChallenges, long rejected, double averageRiskScore,
            List<RiskScoreBucket> scoreDistribution, List<RiskDecisionCount> decisionDistribution) {}
    public record RiskScoreBucket(String range, long count) {}
    public record RiskDecisionCount(String decision, long count) {}
    public record ReviewAuditItem(String actorSubject, String decision, String reason, Instant createdAt) {}
}
