package com.onestopbank.transaction.repository;

import com.onestopbank.transaction.domain.Transfer;
import com.onestopbank.transaction.domain.TransactionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface TransferRepository extends JpaRepository<Transfer, UUID> {
    Optional<Transfer> findByIdempotencyKey(String idempotencyKey);
    Page<Transfer> findByStatusOrderByCreatedAtAsc(TransactionStatus status, Pageable pageable);
}
