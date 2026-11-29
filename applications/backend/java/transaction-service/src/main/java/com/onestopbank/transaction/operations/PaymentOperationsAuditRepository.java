package com.onestopbank.transaction.operations;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.List; import java.util.UUID;
public interface PaymentOperationsAuditRepository extends JpaRepository<PaymentOperationsAudit,UUID> { List<PaymentOperationsAudit> findTop100ByPaymentIdOrderByOccurredAtDesc(UUID paymentId); }
