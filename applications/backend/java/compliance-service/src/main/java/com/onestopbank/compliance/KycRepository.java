package com.onestopbank.compliance;
import org.springframework.data.jpa.repository.JpaRepository;
public interface KycRepository extends JpaRepository<KycProfile,String> {}
