package com.onestopbank.transaction.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.onestopbank.transaction.domain.RiskDecisionAudit;
import com.onestopbank.transaction.domain.RiskDecisionOutbox;
import com.onestopbank.transaction.integration.RiskClient;
import com.onestopbank.transaction.repository.RiskDecisionAuditRepository;
import com.onestopbank.transaction.repository.RiskDecisionOutboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.UUID;

@Service
public class RiskDecisionRecorder {
    private final RiskDecisionAuditRepository auditRepository;
    private final RiskDecisionOutboxRepository outboxRepository;
    private final ObjectMapper mapper;

    public RiskDecisionRecorder(RiskDecisionAuditRepository auditRepository,
                                RiskDecisionOutboxRepository outboxRepository,
                                ObjectMapper mapper) {
        this.auditRepository = auditRepository;
        this.outboxRepository = outboxRepository;
        this.mapper = mapper;
    }

    @Transactional
    public void record(UUID transferId, RiskClient.RiskResult result) {
        String reasons = result.reasons() == null ? "" : String.join(",", result.reasons());
        auditRepository.save(new RiskDecisionAudit(transferId, result.decision(),
                result.riskScore(), reasons, result.modelVersion(), result.policyVersion()));
        var event = new RiskDecisionEvent(UUID.randomUUID(), transferId, result.decision(),
                result.riskScore(), result.reasons(), result.modelVersion(),
                result.policyVersion(), Instant.now());
        try {
            outboxRepository.save(new RiskDecisionOutbox(transferId, "RiskDecisionRecorded",
                    mapper.writeValueAsString(event)));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialize risk decision event", ex);
        }
    }

    public record RiskDecisionEvent(UUID eventId, UUID transactionId, String decision,
            int riskScore, java.util.List<String> reasons, String modelVersion,
            String policyVersion, Instant occurredAt) {}
}
