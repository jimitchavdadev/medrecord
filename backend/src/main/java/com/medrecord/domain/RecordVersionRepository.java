package com.medrecord.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface RecordVersionRepository extends JpaRepository<RecordVersion, UUID> {
    List<RecordVersion> findByPatientRecordIdOrderByVersionNumberDesc(UUID patientRecordId);
}
