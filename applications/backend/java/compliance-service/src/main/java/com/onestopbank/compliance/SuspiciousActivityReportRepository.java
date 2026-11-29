package com.onestopbank.compliance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface SuspiciousActivityReportRepository extends JpaRepository<SuspiciousActivityReport,UUID> {
 Optional<SuspiciousActivityReport> findByAlertId(UUID alertId);
 List<SuspiciousActivityReport> findTop200ByOrderByUpdatedAtDesc();
}
