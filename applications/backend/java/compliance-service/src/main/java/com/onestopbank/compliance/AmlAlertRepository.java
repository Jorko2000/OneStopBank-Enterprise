package com.onestopbank.compliance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface AmlAlertRepository extends JpaRepository<AmlAlert,UUID> {
 Optional<AmlAlert> findBySourceEventId(String sourceEventId);
 List<AmlAlert> findTop200ByStatusInOrderByCreatedAtDesc(Collection<String> statuses);
}
