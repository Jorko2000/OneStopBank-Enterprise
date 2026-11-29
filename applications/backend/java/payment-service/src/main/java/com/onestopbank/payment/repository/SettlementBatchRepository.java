package com.onestopbank.payment.repository;

import com.onestopbank.payment.domain.MerchantSettlementBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface SettlementBatchRepository extends JpaRepository<MerchantSettlementBatch,UUID> {
    List<MerchantSettlementBatch> findByMerchantIdOrderByCreatedAtDesc(String merchantId);
    Optional<MerchantSettlementBatch> findByMerchantIdAndPeriodStartAndPeriodEnd(String merchantId,
        java.time.LocalDate periodStart, java.time.LocalDate periodEnd);
}
