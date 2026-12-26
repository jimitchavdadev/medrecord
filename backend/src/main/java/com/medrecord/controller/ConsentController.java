package com.medrecord.controller;

import com.medrecord.domain.ConsentPolicy;
import com.medrecord.security.JwtAuthFilter;
import com.medrecord.service.ConsentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/consents")
public class ConsentController {
    private final ConsentService service;

    public ConsentController(ConsentService service) {
        this.service = service;
    }

    public record GrantConsentRequest(
            @NotBlank String granteeOrgId,
            @NotBlank String granteeOrgName,
            @NotBlank String scope,
            @Min(1) int validDays
    ) {}

    @GetMapping("/patient/{patientId}")
    public List<ConsentPolicy> list(@PathVariable UUID patientId, @AuthenticationPrincipal JwtAuthFilter.UserPrincipal actor) {
        return service.listForPatient(patientId, actor);
    }

    @PostMapping("/patient/{patientId}")
    public ConsentPolicy grant(
            @PathVariable UUID patientId,
            @Valid @RequestBody GrantConsentRequest req,
            @AuthenticationPrincipal JwtAuthFilter.UserPrincipal actor) {
        return service.grant(patientId, req.granteeOrgId(), req.granteeOrgName(), req.scope(), req.validDays(), actor);
    }

    @PatchMapping("/{consentId}/revoke")
    public ConsentPolicy revoke(@PathVariable UUID consentId, @AuthenticationPrincipal JwtAuthFilter.UserPrincipal actor) {
        return service.revoke(consentId, actor);
    }
}
