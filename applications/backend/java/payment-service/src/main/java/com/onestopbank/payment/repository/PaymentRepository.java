package com.onestopbank.payment.repository;
import com.onestopbank.payment.domain.CardPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface PaymentRepository extends JpaRepository<CardPayment, UUID> {
    Optional<CardPayment> findByIdAndCustomerId(UUID id, String customerId);
    Optional<CardPayment> findByIdempotencyKey(String key);
    List<CardPayment> findByMerchantIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
        String merchantId, java.time.Instant from, java.time.Instant to);
}
