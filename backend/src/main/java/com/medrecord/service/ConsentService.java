package com.medrecord.service;

import com.medrecord.domain.*;
import com.medrecord.security.JwtAuthFilter;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.UUID;

@Service
public class ConsentService {
    private static final Set<String> VALID_SCOPES = Set.of("READ", "EXPORT", "FULL");

    private final ConsentPolicyRepository consents;
    private final PatientRecordRepository patients;
    private final AccessAuditLogRepository audits;

    public ConsentService(ConsentPolicyRepository consents, PatientRecordRepository patients, AccessAuditLogRepository audits) {
        this.consents = consents;
        this.patients = patients;
        this.audits = audits;
    }

    public List<ConsentPolicy> listForPatient(UUID patientId, JwtAuthFilter.UserPrincipal actor) {
        PatientRecord patient = patients.findById(patientId)
                .orElseThrow(() -> new NoSuchElementException("Patient record not found"));
        boolean isCustodian = patient.getCustodianOrgId().equals(actor.orgId()) || "ADMIN".equals(actor.role());
        if (isCustodian) {
            return consents.findByPatientRecordIdOrderByCreatedAtDesc(patientId);
        }
        return consents.findByPatientRecordIdAndGranteeOrgIdAndStatus(patientId, actor.orgId(), "ACTIVE");
    }

    @Transactional
    public ConsentPolicy grant(UUID patientId, String granteeOrgId, String granteeOrgName, String scope, int validDays, JwtAuthFilter.UserPrincipal actor) {
        if (!VALID_SCOPES.contains(scope)) {
            throw new IllegalArgumentException("Scope must be READ, EXPORT, or FULL");
        }
        if (validDays < 1 || validDays > 3650) {
            throw new IllegalArgumentException("validDays must be between 1 and 3650");
        }
        PatientRecord patient = patients.findById(patientId)
                .orElseThrow(() -> new NoSuchElementException("Patient record not found"));
        if (!patient.getCustodianOrgId().equals(actor.orgId()) && !"ADMIN".equals(actor.role())) {
            audits.save(new AccessAuditLog(patient.getId(), patient.getFhirId(), actor.email(), actor.orgId(),
                    "GRANT_CONSENT", "DENIED", "Only custodian organization or ADMIN can grant consent"));
            throw new AccessDeniedException("Only custodian organization or ADMIN can grant consent");
        }

        ConsentPolicy policy = new ConsentPolicy();
        policy.setPatientRecordId(patient.getId());
        policy.setGranteeOrgId(granteeOrgId.trim());
        policy.setGranteeOrgName(granteeOrgName.trim());
        policy.setScope(scope);
        policy.setStatus("ACTIVE");
        policy.setExpiresAt(Instant.now().plus(validDays, ChronoUnit.DAYS));
        policy.setGrantedByEmail(actor.email());

        ConsentPolicy saved = consents.save(policy);
        audits.save(new AccessAuditLog(patient.getId(), patient.getFhirId(), actor.email(), actor.orgId(),
                "GRANT_CONSENT", "ALLOWED", "Granted " + scope + " to " + granteeOrgId));
        return saved;
    }

    @Transactional
    public ConsentPolicy revoke(UUID consentId, JwtAuthFilter.UserPrincipal actor) {
        ConsentPolicy policy = consents.findById(consentId)
                .orElseThrow(() -> new NoSuchElementException("Consent policy not found"));
        PatientRecord patient = patients.findById(policy.getPatientRecordId())
                .orElseThrow(() -> new NoSuchElementException("Patient record not found"));
        if (!patient.getCustodianOrgId().equals(actor.orgId()) && !"ADMIN".equals(actor.role())) {
            audits.save(new AccessAuditLog(patient.getId(), patient.getFhirId(), actor.email(), actor.orgId(),
                    "REVOKE_CONSENT", "DENIED", "Only custodian organization or ADMIN can revoke consent"));
            throw new AccessDeniedException("Only custodian organization or ADMIN can revoke consent");
        }

        policy.setStatus("REVOKED");
        policy.setUpdatedAt(Instant.now());
        ConsentPolicy saved = consents.save(policy);

        audits.save(new AccessAuditLog(patient.getId(), patient.getFhirId(), actor.email(), actor.orgId(),
                "REVOKE_CONSENT", "ALLOWED", "Revoked consent for " + policy.getGranteeOrgId()));
        return saved;
    }

    public void verifyAccess(PatientRecord patient, JwtAuthFilter.UserPrincipal actor, String requiredScope, String action) {
        boolean isCustodian = patient.getCustodianOrgId().equals(actor.orgId()) || "ADMIN".equals(actor.role());
        if (isCustodian) {
            audits.save(new AccessAuditLog(patient.getId(), patient.getFhirId(), actor.email(), actor.orgId(),
                    action, "ALLOWED", "Custodian organization access"));
            return;
        }

        Instant now = Instant.now();
        List<ConsentPolicy> activePolicies = consents.findByPatientRecordIdAndGranteeOrgIdAndStatus(
                patient.getId(), actor.orgId(), "ACTIVE");

        boolean allowed = activePolicies.stream()
                .filter(p -> p.getExpiresAt().isAfter(now))
                .anyMatch(p -> scopeSatisfies(p.getScope(), requiredScope));

        if (!allowed) {
            audits.save(new AccessAuditLog(patient.getId(), patient.getFhirId(), actor.email(), actor.orgId(),
                    action, "DENIED", "No active consent for org " + actor.orgId() + " with scope " + requiredScope));
            throw new AccessDeniedException("Active patient consent required for " + actor.orgId() + " (" + requiredScope + ")");
        }

        audits.save(new AccessAuditLog(patient.getId(), patient.getFhirId(), actor.email(), actor.orgId(),
                action, "ALLOWED", "Verified active consent policy"));
    }

    public boolean hasActiveAccess(PatientRecord patient, JwtAuthFilter.UserPrincipal actor, String requiredScope) {
        if (patient.getCustodianOrgId().equals(actor.orgId()) || "ADMIN".equals(actor.role())) {
            return true;
        }
        Instant now = Instant.now();
        return consents.findByPatientRecordIdAndGranteeOrgIdAndStatus(patient.getId(), actor.orgId(), "ACTIVE")
                .stream()
                .filter(p -> p.getExpiresAt().isAfter(now))
                .anyMatch(p -> scopeSatisfies(p.getScope(), requiredScope));
    }

    private boolean scopeSatisfies(String granted, String required) {
        if ("FULL".equals(granted)) return true;
        if ("EXPORT".equals(granted)) return "EXPORT".equals(required) || "READ".equals(required);
        return granted.equals(required);
    }
}
