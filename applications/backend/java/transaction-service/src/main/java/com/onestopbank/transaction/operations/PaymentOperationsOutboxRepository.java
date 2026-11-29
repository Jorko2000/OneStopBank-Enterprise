package com.onestopbank.transaction.operations;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.UUID;
public interface PaymentOperationsOutboxRepository extends JpaRepository<PaymentOperationsOutbox,UUID> {}
