package com.medrecord.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface PatientRecordRepository extends JpaRepository<PatientRecord, UUID> {
    Optional<PatientRecord> findByFhirId(String fhirId);
}
