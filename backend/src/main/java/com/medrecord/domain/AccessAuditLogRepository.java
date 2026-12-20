package com.medrecord.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface AccessAuditLogRepository extends JpaRepository<AccessAuditLog, UUID> {
    List<AccessAuditLog> findTop50ByOrderByCreatedAtDesc();
    List<AccessAuditLog> findByPatientRecordIdOrderByCreatedAtDesc(UUID patientRecordId);
}
