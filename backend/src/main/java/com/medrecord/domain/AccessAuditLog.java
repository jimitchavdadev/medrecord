package com.medrecord.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "access_audit_logs")
public class AccessAuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID patientRecordId;

    @Column(nullable = false)
    private String fhirPatientId;

    @Column(nullable = false)
    private String actorEmail;

    @Column(nullable = false)
    private String actorOrgId;

    @Column(nullable = false)
    private String action;

    @Column(nullable = false)
    private String decision; // ALLOWED, DENIED

    @Column(nullable = false)
    private String reason;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public AccessAuditLog() {}

    public AccessAuditLog(UUID patientRecordId, String fhirPatientId, String actorEmail, String actorOrgId, String action, String decision, String reason) {
        this.patientRecordId = patientRecordId;
        this.fhirPatientId = fhirPatientId;
        this.actorEmail = actorEmail;
        this.actorOrgId = actorOrgId;
        this.action = action;
        this.decision = decision;
        this.reason = reason;
    }

    public UUID getId() { return id; }
    public UUID getPatientRecordId() { return patientRecordId; }
    public String getFhirPatientId() { return fhirPatientId; }
    public String getActorEmail() { return actorEmail; }
    public String getActorOrgId() { return actorOrgId; }
    public String getAction() { return action; }
    public String getDecision() { return decision; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
}
