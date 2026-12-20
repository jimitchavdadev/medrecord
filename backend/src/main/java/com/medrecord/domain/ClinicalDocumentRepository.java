package com.medrecord.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface ClinicalDocumentRepository extends JpaRepository<ClinicalDocument, UUID> {
    List<ClinicalDocument> findByPatientRecordIdOrderByCreatedAtDesc(UUID patientRecordId);
}
