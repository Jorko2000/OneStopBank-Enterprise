package com.onestopbank.compliance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface FraudCaseRepository extends JpaRepository<FraudCase,UUID>{
 Optional<FraudCase> findByAlertId(UUID alertId);
 List<FraudCase> findTop200ByOrderByUpdatedAtDesc();
}
