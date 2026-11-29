package com.onestopbank.payment.repository;
import com.onestopbank.payment.domain.BankCard;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface CardRepository extends JpaRepository<BankCard, UUID> {
    List<BankCard> findByCustomerId(String customerId);
    Optional<BankCard> findByIdAndCustomerId(UUID id, String customerId);
}
