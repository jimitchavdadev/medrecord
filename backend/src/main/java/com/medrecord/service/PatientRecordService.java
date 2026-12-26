package com.medrecord.service;

import com.medrecord.domain.*;
import com.medrecord.security.JwtAuthFilter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.*;

@Service
public class PatientRecordService {
    private final PatientRecordRepository patients;
    private final RecordVersionRepository versions;
    private final ClinicalDocumentRepository documents;
    private final ConsentService consentService;
    private final ObjectMapper mapper;

    public PatientRecordService(
            PatientRecordRepository patients,
            RecordVersionRepository versions,
            ClinicalDocumentRepository documents,
            ConsentService consentService,
            ObjectMapper mapper) {
        this.patients = patients;
        this.versions = versions;
        this.documents = documents;
        this.consentService = consentService;
        this.mapper = mapper;
    }

    public record PatientSummary(
            UUID id,
            String fhirId,
            String givenName,
            String familyName,
            String birthDate,
            String gender,
            String bloodType,
            String allergiesJson,
            String conditionsJson,
            String medicationsJson,
            String custodianOrgId,
            int currentVersion,
            Instant updatedAt
    ) {}

    public List<PatientSummary> listAll(JwtAuthFilter.UserPrincipal actor) {
        return patients.findAll().stream().map(rec -> {
            boolean allowed = consentService.hasActiveAccess(rec, actor, "READ");
            return new PatientSummary(
                    rec.getId(),
                    rec.getFhirId(),
                    rec.getGivenName(),
                    rec.getFamilyName(),
                    allowed ? rec.getBirthDate() : "RESTRICTED",
                    rec.getGender(),
                    allowed ? rec.getBloodType() : "RESTRICTED",
                    allowed ? rec.getAllergiesJson() : "[]",
                    allowed ? rec.getConditionsJson() : "[]",
                    allowed ? rec.getMedicationsJson() : "[]",
                    rec.getCustodianOrgId(),
                    rec.getCurrentVersion(),
                    rec.getUpdatedAt()
            );
        }).toList();
    }

    public PatientRecord getById(UUID id, JwtAuthFilter.UserPrincipal actor) {
        PatientRecord patient = patients.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Patient record not found"));
        consentService.verifyAccess(patient, actor, "READ", "READ_PATIENT");
        return patient;
    }

    public PatientRecord getByFhirId(String fhirId, JwtAuthFilter.UserPrincipal actor) {
        PatientRecord patient = patients.findByFhirId(fhirId)
                .orElseThrow(() -> new NoSuchElementException("FHIR Patient not found: " + fhirId));
        consentService.verifyAccess(patient, actor, "READ", "READ_FHIR_PATIENT");
        return patient;
    }

    @Transactional
    public PatientRecord create(
            String givenName,
            String familyName,
            String birthDate,
            String gender,
            String bloodType,
            List<String> allergies,
            List<String> conditions,
            List<String> medications,
            JwtAuthFilter.UserPrincipal actor) {
        PatientRecord rec = new PatientRecord();
        rec.setFhirId("pat-" + UUID.randomUUID().toString().substring(0, 8));
        rec.setGivenName(givenName.trim());
        rec.setFamilyName(familyName.trim());
        rec.setBirthDate(birthDate.trim());
        rec.setGender(gender.trim().toLowerCase());
        rec.setBloodType(bloodType.trim().toUpperCase());
        rec.setAllergiesJson(toJson(allergies));
        rec.setConditionsJson(toJson(conditions));
        rec.setMedicationsJson(toJson(medications));
        rec.setCustodianOrgId(actor.orgId());
        rec.setCurrentVersion(1);

        PatientRecord saved = patients.save(rec);
        versions.save(new RecordVersion(saved.getId(), 1, toJson(toFhirPatient(saved)),
                "Initial structured record creation", actor.email(), actor.orgName()));
        return saved;
    }

    @Transactional
    public PatientRecord update(
            UUID id,
            String bloodType,
            List<String> allergies,
            List<String> conditions,
            List<String> medications,
            String changeNote,
            JwtAuthFilter.UserPrincipal actor) {
        PatientRecord rec = patients.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Patient record not found"));
        consentService.verifyAccess(rec, actor, "FULL", "UPDATE_RECORD");

        int nextVer = rec.getCurrentVersion() + 1;
        rec.setBloodType(bloodType.trim().toUpperCase());
        rec.setAllergiesJson(toJson(allergies));
        rec.setConditionsJson(toJson(conditions));
        rec.setMedicationsJson(toJson(medications));
        rec.setCurrentVersion(nextVer);
        rec.setUpdatedAt(Instant.now());

        PatientRecord saved = patients.save(rec);
        versions.save(new RecordVersion(saved.getId(), nextVer, toJson(toFhirPatient(saved)),
                changeNote != null && !changeNote.isBlank() ? changeNote.trim() : "Clinical record update",
                actor.email(), actor.orgName()));
        return saved;
    }

    public List<RecordVersion> getVersions(UUID id, JwtAuthFilter.UserPrincipal actor) {
        PatientRecord rec = patients.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Patient record not found"));
        consentService.verifyAccess(rec, actor, "READ", "READ_VERSIONS");
        return versions.findByPatientRecordIdOrderByVersionNumberDesc(id);
    }

    public Map<String, Object> buildFhirPatient(PatientRecord rec) {
        return toFhirPatient(rec);
    }

    public Map<String, Object> exportFhirBundle(String fhirId, JwtAuthFilter.UserPrincipal actor) {
        PatientRecord rec = patients.findByFhirId(fhirId)
                .orElseThrow(() -> new NoSuchElementException("FHIR Patient not found: " + fhirId));
        consentService.verifyAccess(rec, actor, "EXPORT", "EXPORT_BUNDLE");

        List<ClinicalDocument> docs = documents.findByPatientRecordIdOrderByCreatedAtDesc(rec.getId());
        List<Map<String, Object>> entries = new ArrayList<>();
        entries.add(Map.of(
                "fullUrl", "urn:uuid:" + rec.getId(),
                "resource", toFhirPatient(rec)
        ));

        for (ClinicalDocument doc : docs) {
            entries.add(Map.of(
                    "fullUrl", "urn:uuid:" + doc.getId(),
                    "resource", Map.of(
                            "resourceType", "DocumentReference",
                            "id", doc.getFhirDocumentId(),
                            "status", "current",
                            "subject", Map.of("reference", "Patient/" + rec.getFhirId()),
                            "description", doc.getTitle(),
                            "content", List.of(Map.of(
                                    "attachment", Map.of(
                                            "contentType", doc.getContentType(),
                                            "size", doc.getSizeBytes(),
                                            "hash", doc.getSha256Checksum(),
                                            "title", doc.getTitle()
                                    )
                            ))
                    )
            ));
        }

        Map<String, Object> bundle = new LinkedHashMap<>();
        bundle.put("resourceType", "Bundle");
        bundle.put("id", "bundle-" + rec.getFhirId() + "-v" + rec.getCurrentVersion());
        bundle.put("type", "collection");
        bundle.put("timestamp", Instant.now().toString());
        bundle.put("total", entries.size());
        bundle.put("entry", entries);
        return bundle;
    }

    private Map<String, Object> toFhirPatient(PatientRecord rec) {
        Map<String, Object> fhir = new LinkedHashMap<>();
        fhir.put("resourceType", "Patient");
        fhir.put("id", rec.getFhirId());
        fhir.put("meta", Map.of(
                "versionId", String.valueOf(rec.getCurrentVersion()),
                "lastUpdated", rec.getUpdatedAt().toString()
        ));
        fhir.put("name", List.of(Map.of(
                "use", "official",
                "family", rec.getFamilyName(),
                "given", List.of(rec.getGivenName())
        )));
        fhir.put("gender", rec.getGender());
        fhir.put("birthDate", rec.getBirthDate());
        fhir.put("managingOrganization", Map.of("reference", "Organization/" + rec.getCustodianOrgId()));
        fhir.put("extension", List.of(
                Map.of("url", "http://medrecord.local/fhir/StructureDefinition/blood-type", "valueString", rec.getBloodType()),
                Map.of("url", "http://medrecord.local/fhir/StructureDefinition/allergies", "valueString", rec.getAllergiesJson()),
                Map.of("url", "http://medrecord.local/fhir/StructureDefinition/conditions", "valueString", rec.getConditionsJson()),
                Map.of("url", "http://medrecord.local/fhir/StructureDefinition/medications", "valueString", rec.getMedicationsJson())
        ));
        return fhir;
    }

    private String toJson(Object obj) {
        try {
            return mapper.writeValueAsString(obj != null ? obj : List.of());
        } catch (Exception e) {
            return "[]";
        }
    }
}
