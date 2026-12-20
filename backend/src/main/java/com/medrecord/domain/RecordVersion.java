package com.medrecord.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "record_versions")
public class RecordVersion {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID patientRecordId;

    @Column(nullable = false)
    private int versionNumber;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String snapshotJson;

    @Column(nullable = false)
    private String changeNote;

    @Column(nullable = false)
    private String authoredByEmail;

    @Column(nullable = false)
    private String authoredByOrg;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public RecordVersion() {}

    public RecordVersion(UUID patientRecordId, int versionNumber, String snapshotJson, String changeNote, String authoredByEmail, String authoredByOrg) {
        this.patientRecordId = patientRecordId;
        this.versionNumber = versionNumber;
        this.snapshotJson = snapshotJson;
        this.changeNote = changeNote;
        this.authoredByEmail = authoredByEmail;
        this.authoredByOrg = authoredByOrg;
    }

    public UUID getId() { return id; }
    public UUID getPatientRecordId() { return patientRecordId; }
    public int getVersionNumber() { return versionNumber; }
    public String getSnapshotJson() { return snapshotJson; }
    public String getChangeNote() { return changeNote; }
    public String getAuthoredByEmail() { return authoredByEmail; }
    public String getAuthoredByOrg() { return authoredByOrg; }
    public Instant getCreatedAt() { return createdAt; }
}
