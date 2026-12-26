package com.medrecord.controller;

import com.medrecord.domain.ClinicalDocument;
import com.medrecord.security.JwtAuthFilter;
import com.medrecord.service.DocumentService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {
    private final DocumentService service;

    public DocumentController(DocumentService service) {
        this.service = service;
    }

    @GetMapping("/patient/{patientId}")
    public List<ClinicalDocument> list(@PathVariable UUID patientId, @AuthenticationPrincipal JwtAuthFilter.UserPrincipal actor) {
        return service.listForPatient(patientId, actor);
    }

    @PostMapping(value = "/patient/{patientId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ClinicalDocument upload(
            @PathVariable UUID patientId,
            @RequestParam(required = false) String title,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal JwtAuthFilter.UserPrincipal actor) {
        return service.ingest(patientId, title, file, actor);
    }

    @GetMapping("/{documentId}/download")
    public ResponseEntity<byte[]> download(@PathVariable UUID documentId, @AuthenticationPrincipal JwtAuthFilter.UserPrincipal actor) {
        DocumentService.DownloadedDocument doc = service.download(documentId, actor);
        String safeTitle = doc.metadata().getTitle().replaceAll("[^a-zA-Z0-9._-]", "_");
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + safeTitle + "\"")
                .contentType(MediaType.parseMediaType(doc.metadata().getContentType()))
                .body(doc.bytes());
    }
}
