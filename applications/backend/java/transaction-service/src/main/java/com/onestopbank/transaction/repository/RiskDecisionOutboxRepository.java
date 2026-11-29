package com.onestopbank.transaction.repository;

import com.onestopbank.transaction.domain.RiskDecisionOutbox;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface RiskDecisionOutboxRepository extends JpaRepository<RiskDecisionOutbox, UUID> {
    List<RiskDecisionOutbox> findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
            String status, Instant now);
}
