package com.onestopbank.ledger.repository;

import com.onestopbank.ledger.domain.JournalTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface JournalTransactionRepository extends JpaRepository<JournalTransaction, UUID> {
    Optional<JournalTransaction> findByIdempotencyKey(String idempotencyKey);
}
