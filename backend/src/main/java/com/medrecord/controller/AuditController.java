package com.medrecord.controller;

import com.medrecord.domain.AccessAuditLog;
import com.medrecord.domain.AccessAuditLogRepository;
import com.medrecord.domain.PatientRecord;
import com.medrecord.domain.PatientRecordRepository;
import com.medrecord.security.JwtAuthFilter;
import com.medrecord.service.ConsentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@RestController
@RequestMapping("/api/audit")
public class AuditController {
    private final AccessAuditLogRepository audits;
    private final PatientRecordRepository patients;
    private final ConsentService consentService;

    public AuditController(AccessAuditLogRepository audits, PatientRecordRepository patients, ConsentService consentService) {
        this.audits = audits;
        this.patients = patients;
        this.consentService = consentService;
    }

    @GetMapping
    public List<AccessAuditLog> recent(@AuthenticationPrincipal JwtAuthFilter.UserPrincipal actor) {
        if ("ADMIN".equals(actor.role())) {
            return audits.findTop50ByOrderByCreatedAtDesc();
        }
        return audits.findTop50ByOrderByCreatedAtDesc().stream()
                .filter(a -> actor.orgId().equals(a.getActorOrgId())
                        || patients.findById(a.getPatientRecordId()).map(p -> actor.orgId().equals(p.getCustodianOrgId())).orElse(false))
                .toList();
    }

    @GetMapping("/patient/{patientId}")
    public List<AccessAuditLog> forPatient(@PathVariable UUID patientId, @AuthenticationPrincipal JwtAuthFilter.UserPrincipal actor) {
        PatientRecord patient = patients.findById(patientId)
                .orElseThrow(() -> new NoSuchElementException("Patient record not found"));
        consentService.verifyAccess(patient, actor, "READ", "READ_AUDIT");
        return audits.findByPatientRecordIdOrderByCreatedAtDesc(patientId);
    }
}
