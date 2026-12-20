package com.medrecord.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "clinical_documents")
public class ClinicalDocument {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID patientRecordId;

    @Column(nullable = false, unique = true)
    private String fhirDocumentId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String contentType;

    @Column(nullable = false)
    private long sizeBytes;

    @Column(nullable = false)
    private String sha256Checksum;

    @Column(nullable = false)
    private String objectKey;

    @Column(nullable = false)
    private String uploadedByEmail;

    @Column(nullable = false)
    private String uploadedByOrg;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public UUID getId() { return id; }
    public UUID getPatientRecordId() { return patientRecordId; }
    public void setPatientRecordId(UUID patientRecordId) { this.patientRecordId = patientRecordId; }
    public String getFhirDocumentId() { return fhirDocumentId; }
    public void setFhirDocumentId(String fhirDocumentId) { this.fhirDocumentId = fhirDocumentId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(long sizeBytes) { this.sizeBytes = sizeBytes; }
    public String getSha256Checksum() { return sha256Checksum; }
    public void setSha256Checksum(String sha256Checksum) { this.sha256Checksum = sha256Checksum; }
    public String getObjectKey() { return objectKey; }
    public void setObjectKey(String objectKey) { this.objectKey = objectKey; }
    public String getUploadedByEmail() { return uploadedByEmail; }
    public void setUploadedByEmail(String uploadedByEmail) { this.uploadedByEmail = uploadedByEmail; }
    public String getUploadedByOrg() { return uploadedByOrg; }
    public void setUploadedByOrg(String uploadedByOrg) { this.uploadedByOrg = uploadedByOrg; }
    public Instant getCreatedAt() { return createdAt; }
}
