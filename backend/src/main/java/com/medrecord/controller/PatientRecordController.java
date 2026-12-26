package com.medrecord.controller;

import com.medrecord.domain.PatientRecord;
import com.medrecord.domain.RecordVersion;
import com.medrecord.security.JwtAuthFilter;
import com.medrecord.service.PatientRecordService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
public class PatientRecordController {
    private final PatientRecordService service;

    public PatientRecordController(PatientRecordService service) {
        this.service = service;
    }

    public record CreatePatientRequest(
            @NotBlank String givenName,
            @NotBlank String familyName,
            @NotBlank String birthDate,
            @NotBlank String gender,
            @NotBlank String bloodType,
            List<String> allergies,
            List<String> conditions,
            List<String> medications
    ) {}

    public record UpdatePatientRequest(
            @NotBlank String bloodType,
            List<String> allergies,
            List<String> conditions,
            List<String> medications,
            String changeNote
    ) {}

    @GetMapping("/api/records")
    public List<PatientRecordService.PatientSummary> list(@AuthenticationPrincipal JwtAuthFilter.UserPrincipal actor) {
        return service.listAll(actor);
    }

    @GetMapping("/api/records/{id}")
    public PatientRecord getOne(@PathVariable UUID id, @AuthenticationPrincipal JwtAuthFilter.UserPrincipal actor) {
        return service.getById(id, actor);
    }

    @PostMapping("/api/records")
    public PatientRecord create(@Valid @RequestBody CreatePatientRequest req, @AuthenticationPrincipal JwtAuthFilter.UserPrincipal actor) {
        return service.create(req.givenName(), req.familyName(), req.birthDate(), req.gender(), req.bloodType(),
                req.allergies(), req.conditions(), req.medications(), actor);
    }

    @PutMapping("/api/records/{id}")
    public PatientRecord update(@PathVariable UUID id, @Valid @RequestBody UpdatePatientRequest req, @AuthenticationPrincipal JwtAuthFilter.UserPrincipal actor) {
        return service.update(id, req.bloodType(), req.allergies(), req.conditions(), req.medications(), req.changeNote(), actor);
    }

    @GetMapping("/api/records/{id}/versions")
    public List<RecordVersion> versions(@PathVariable UUID id, @AuthenticationPrincipal JwtAuthFilter.UserPrincipal actor) {
        return service.getVersions(id, actor);
    }

    @GetMapping("/api/fhir/Patient/{fhirId}")
    public Map<String, Object> fhirPatient(@PathVariable String fhirId, @AuthenticationPrincipal JwtAuthFilter.UserPrincipal actor) {
        PatientRecord rec = service.getByFhirId(fhirId, actor);
        return service.buildFhirPatient(rec);
    }

    @GetMapping("/api/fhir/Patient/{fhirId}/$everything")
    public Map<String, Object> fhirEverything(@PathVariable String fhirId, @AuthenticationPrincipal JwtAuthFilter.UserPrincipal actor) {
        return service.exportFhirBundle(fhirId, actor);
    }

    @GetMapping("/api/fhir/Patient/{fhirId}/export")
    public ResponseEntity<Map<String, Object>> exportBundle(@PathVariable String fhirId, @AuthenticationPrincipal JwtAuthFilter.UserPrincipal actor) {
        Map<String, Object> bundle = service.exportFhirBundle(fhirId, actor);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fhirId + "-fhir-bundle.json\"")
                .contentType(MediaType.APPLICATION_JSON)
                .body(bundle);
    }
}
