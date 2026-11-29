package com.onestopbank.compliance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface ComplianceAuditRepository extends JpaRepository<ComplianceAudit,UUID> {
 List<ComplianceAudit> findTop200ByTargetTypeAndTargetIdOrderByCreatedAtDesc(String type,String id);
}
