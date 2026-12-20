package com.medrecord.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "consent_policies")
public class ConsentPolicy {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID patientRecordId;

    @Column(nullable = false)
    private String granteeOrgId;

    @Column(nullable = false)
    private String granteeOrgName;

    @Column(nullable = false)
    private String scope; // READ, EXPORT, FULL

    @Column(nullable = false)
    private String status = "ACTIVE"; // ACTIVE, REVOKED

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private String grantedByEmail;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    public UUID getId() { return id; }
    public UUID getPatientRecordId() { return patientRecordId; }
    public void setPatientRecordId(UUID patientRecordId) { this.patientRecordId = patientRecordId; }
    public String getGranteeOrgId() { return granteeOrgId; }
    public void setGranteeOrgId(String granteeOrgId) { this.granteeOrgId = granteeOrgId; }
    public String getGranteeOrgName() { return granteeOrgName; }
    public void setGranteeOrgName(String granteeOrgName) { this.granteeOrgName = granteeOrgName; }
    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public String getGrantedByEmail() { return grantedByEmail; }
    public void setGrantedByEmail(String grantedByEmail) { this.grantedByEmail = grantedByEmail; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
