package com.onestopbank.ledger.repository;

import com.onestopbank.ledger.domain.OperationsAuditEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface OperationsAuditRepository extends JpaRepository<OperationsAuditEvent, UUID> {
    Page<OperationsAuditEvent> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
