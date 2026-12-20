package com.medrecord.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ConsentPolicyRepository extends JpaRepository<ConsentPolicy, UUID> {
    List<ConsentPolicy> findByPatientRecordIdOrderByCreatedAtDesc(UUID patientRecordId);
    List<ConsentPolicy> findByPatientRecordIdAndGranteeOrgIdAndStatus(UUID patientRecordId, String granteeOrgId, String status);
}
