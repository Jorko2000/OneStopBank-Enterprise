package com.onestopbank.transaction.operations;
import org.springframework.data.jpa.repository.JpaRepository; import org.springframework.data.jpa.repository.JpaSpecificationExecutor; import java.util.UUID;
public interface OperationalPaymentRepository extends JpaRepository<OperationalPayment,UUID>, JpaSpecificationExecutor<OperationalPayment> {}
