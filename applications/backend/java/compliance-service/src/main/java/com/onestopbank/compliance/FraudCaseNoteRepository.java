package com.onestopbank.compliance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface FraudCaseNoteRepository extends JpaRepository<FraudCaseNote,UUID>{
 List<FraudCaseNote> findByCaseIdOrderByCreatedAtAsc(UUID caseId);
}
