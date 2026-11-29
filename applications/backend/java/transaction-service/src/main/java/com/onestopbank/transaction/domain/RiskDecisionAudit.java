package com.onestopbank.transaction.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "risk_decision_audit", indexes = {
        @Index(name = "idx_risk_audit_transfer_time", columnList = "transfer_id, evaluated_at")
})
public class RiskDecisionAudit {
    @Id private UUID id;
    @Column(name = "transfer_id", nullable = false) private UUID transferId;
    @Column(name = "decision", nullable = false, length = 30) private String decision;
    @Column(name = "risk_score", nullable = false) private int riskScore;
    @Column(name = "reason_codes", nullable = false, columnDefinition = "TEXT") private String reasonCodes;
    @Column(name = "model_version", nullable = false, length = 80) private String modelVersion;
    @Column(name = "policy_version", length = 80) private String policyVersion;
    @Column(name = "evaluated_at", nullable = false) private Instant evaluatedAt;

    protected RiskDecisionAudit() {}

    public RiskDecisionAudit(UUID transferId, String decision, int riskScore,
                             String reasonCodes, String modelVersion, String policyVersion) {
        this.id = UUID.randomUUID();
        this.transferId = transferId;
        this.decision = decision;
        this.riskScore = riskScore;
        this.reasonCodes = reasonCodes;
        this.modelVersion = modelVersion == null ? "unknown" : modelVersion;
        this.policyVersion = policyVersion;
        this.evaluatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getTransferId() { return transferId; }
    public String getDecision() { return decision; }
    public int getRiskScore() { return riskScore; }
    public String getReasonCodes() { return reasonCodes; }
    public String getModelVersion() { return modelVersion; }
    public String getPolicyVersion() { return policyVersion; }
    public Instant getEvaluatedAt() { return evaluatedAt; }
}
