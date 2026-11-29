package com.onestopbank.transaction.repository;

import com.onestopbank.transaction.domain.RiskDecisionAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface RiskDecisionAuditRepository extends JpaRepository<RiskDecisionAudit, UUID> {
    List<RiskDecisionAudit> findByTransferIdOrderByEvaluatedAtAsc(UUID transferId);
    List<RiskDecisionAudit> findByEvaluatedAtAfterOrderByEvaluatedAtAsc(java.time.Instant since);
    long countByEvaluatedAtAfter(java.time.Instant since);
    long countByEvaluatedAtAfterAndDecision(java.time.Instant since, String decision);
}
