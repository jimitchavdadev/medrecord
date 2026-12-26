package com.medrecord.service;

import com.medrecord.domain.*;
import com.medrecord.security.JwtAuthFilter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class DocumentService {
    private final ClinicalDocumentRepository documents;
    private final PatientRecordRepository patients;
    private final MinioStorageService storage;
    private final ConsentService consentService;

    public DocumentService(
            ClinicalDocumentRepository documents,
            PatientRecordRepository patients,
            MinioStorageService storage,
            ConsentService consentService) {
        this.documents = documents;
        this.patients = patients;
        this.storage = storage;
        this.consentService = consentService;
    }

    public List<ClinicalDocument> listForPatient(UUID patientId, JwtAuthFilter.UserPrincipal actor) {
        PatientRecord patient = patients.findById(patientId)
                .orElseThrow(() -> new NoSuchElementException("Patient record not found"));
        consentService.verifyAccess(patient, actor, "READ", "LIST_DOCUMENTS");
        return documents.findByPatientRecordIdOrderByCreatedAtDesc(patientId);
    }

    @Transactional
    public ClinicalDocument ingest(UUID patientId, String title, MultipartFile file, JwtAuthFilter.UserPrincipal actor) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file cannot be empty");
        }
        PatientRecord patient = patients.findById(patientId)
                .orElseThrow(() -> new NoSuchElementException("Patient record not found"));
        consentService.verifyAccess(patient, actor, "FULL", "UPLOAD_DOCUMENT");

        try {
            byte[] bytes = file.getBytes();
            String sha256 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            String fhirDocId = "doc-" + UUID.randomUUID().toString().substring(0, 8);
            String rawName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "document.bin";
            String safeName = rawName.replaceAll("[^a-zA-Z0-9._-]", "_");
            String objectKey = patient.getFhirId() + "/" + fhirDocId + "-" + safeName;

            storage.upload(objectKey, bytes, file.getContentType());

            ClinicalDocument doc = new ClinicalDocument();
            doc.setPatientRecordId(patient.getId());
            doc.setFhirDocumentId(fhirDocId);
            doc.setTitle(title != null && !title.isBlank() ? title.trim() : file.getOriginalFilename());
            doc.setContentType(file.getContentType() != null ? file.getContentType() : "application/octet-stream");
            doc.setSizeBytes(bytes.length);
            doc.setSha256Checksum(sha256);
            doc.setObjectKey(objectKey);
            doc.setUploadedByEmail(actor.email());
            doc.setUploadedByOrg(actor.orgName());
            return documents.save(doc);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Document ingestion failed: " + e.getMessage(), e);
        }
    }

    public record DownloadedDocument(ClinicalDocument metadata, byte[] bytes) {}

    public DownloadedDocument download(UUID documentId, JwtAuthFilter.UserPrincipal actor) {
        ClinicalDocument doc = documents.findById(documentId)
                .orElseThrow(() -> new NoSuchElementException("Document not found"));
        PatientRecord patient = patients.findById(doc.getPatientRecordId())
                .orElseThrow(() -> new NoSuchElementException("Patient record not found"));
        consentService.verifyAccess(patient, actor, "READ", "DOWNLOAD_DOCUMENT");

        byte[] bytes = storage.download(doc.getObjectKey());
        return new DownloadedDocument(doc, bytes);
    }
}
