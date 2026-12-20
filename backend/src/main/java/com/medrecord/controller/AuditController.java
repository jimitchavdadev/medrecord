package com.medrecord.controller;

import com.medrecord.domain.AccessAuditLog;
import com.medrecord.domain.AccessAuditLogRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/audit")
public class AuditController {
    private final AccessAuditLogRepository audits;

    public AuditController(AccessAuditLogRepository audits) {
        this.audits = audits;
    }

    @GetMapping
    public List<AccessAuditLog> recent() {
        return audits.findTop50ByOrderByCreatedAtDesc();
    }

    @GetMapping("/patient/{patientId}")
    public List<AccessAuditLog> forPatient(@PathVariable UUID patientId) {
        return audits.findByPatientRecordIdOrderByCreatedAtDesc(patientId);
    }
}
