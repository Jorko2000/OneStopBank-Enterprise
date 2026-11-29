package com.onestopbank.transaction.repository;

import com.onestopbank.transaction.domain.TransferReviewAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface TransferReviewAuditRepository extends JpaRepository<TransferReviewAudit,UUID> {
    java.util.List<TransferReviewAudit> findByTransferIdOrderByCreatedAtAsc(UUID transferId);
}
