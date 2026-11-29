package com.onestopbank.ledger.repository;

import com.onestopbank.ledger.domain.JournalEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, UUID> {
    List<JournalEntry> findByJournalTransactionId(UUID transactionId);
    Page<JournalEntry> findByAccountIdOrderByCreatedAtDesc(UUID accountId, Pageable pageable);
}
