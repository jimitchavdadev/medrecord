package com.medrecord;

import com.medrecord.domain.AccessAuditLogRepository;
import com.medrecord.domain.PatientRecordRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class MedRecordIntegrationTests {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired PatientRecordRepository patients;
    @Autowired AccessAuditLogRepository audits;

    private String login(String email) throws Exception {
        MvcResult res = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"MedRecord!2026\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = mapper.readTree(res.getResponse().getContentAsString());
        return node.get("accessToken").asString();
    }

    @Test
    void enforcesConsentPoliciesAndAuditsAccessAcrossOrganizations() throws Exception {
        mvc.perform(get("/api/records")).andExpect(status().isUnauthorized());

        String providerToken = login("provider@medrecord.local");
        String partnerToken = login("partner@medrecord.local");

        mvc.perform(get("/api/fhir/Patient/pat-1001")
                        .header("Authorization", "Bearer " + partnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Patient"))
                .andExpect(jsonPath("$.id").value("pat-1001"));

        mvc.perform(get("/api/fhir/Patient/pat-1001/$everything")
                        .header("Authorization", "Bearer " + partnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"));

        mvc.perform(get("/api/fhir/Patient/pat-1002")
                        .header("Authorization", "Bearer " + partnerToken))
                .andExpect(status().isForbidden());

        var pat2 = patients.findByFhirId("pat-1002").orElseThrow();
        assertThat(audits.findByPatientRecordIdOrderByCreatedAtDesc(pat2.getId()))
                .anyMatch(a -> "DENIED".equals(a.getDecision()) && "ORG-CITY-CLINIC".equals(a.getActorOrgId()));

        // External partner cannot self-grant consent on unconsented patient (IDOR prevention)
        mvc.perform(post("/api/consents/patient/" + pat2.getId())
                        .header("Authorization", "Bearer " + partnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"granteeOrgId\":\"ORG-CITY-CLINIC\",\"granteeOrgName\":\"City Diagnostic Clinic\",\"scope\":\"FULL\",\"validDays\":30}"))
                .andExpect(status().isForbidden());

        // List endpoint redacts clinical PHI for unconsented records
        MvcResult listRes = mvc.perform(get("/api/records")
                        .header("Authorization", "Bearer " + partnerToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode listJson = mapper.readTree(listRes.getResponse().getContentAsString());
        for (JsonNode item : listJson) {
            if ("pat-1002".equals(item.get("fhirId").asString())) {
                assertThat(item.get("bloodType").asString()).isEqualTo("RESTRICTED");
                assertThat(item.get("allergiesJson").asString()).isEqualTo("[]");
            }
        }

        MvcResult grantRes = mvc.perform(post("/api/consents/patient/" + pat2.getId())
                        .header("Authorization", "Bearer " + providerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"granteeOrgId\":\"ORG-CITY-CLINIC\",\"granteeOrgName\":\"City Diagnostic Clinic\",\"scope\":\"READ\",\"validDays\":30}"))
                .andExpect(status().isOk())
                .andReturn();
        String consentId = mapper.readTree(grantRes.getResponse().getContentAsString()).get("id").asString();

        mvc.perform(get("/api/fhir/Patient/pat-1002")
                        .header("Authorization", "Bearer " + partnerToken))
                .andExpect(status().isOk());

        mvc.perform(patch("/api/consents/" + consentId + "/revoke")
                        .header("Authorization", "Bearer " + providerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REVOKED"));

        mvc.perform(get("/api/fhir/Patient/pat-1002")
                        .header("Authorization", "Bearer " + partnerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void versionsClinicalRecordUpdatesAndIngestsDocumentsIntoMinio() throws Exception {
        String providerToken = login("provider@medrecord.local");
        var pat1 = patients.findByFhirId("pat-1001").orElseThrow();
        int initialVersion = pat1.getCurrentVersion();

        mvc.perform(put("/api/records/" + pat1.getId())
                        .header("Authorization", "Bearer " + providerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bloodType\":\"O+\",\"allergies\":[\"Penicillin\",\"Latex\"],\"conditions\":[\"Type 2 Diabetes\"],\"medications\":[\"Metformin 500mg\"],\"changeNote\":\"Added latex allergy\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentVersion").value(initialVersion + 1));

        mvc.perform(get("/api/records/" + pat1.getId() + "/versions")
                        .header("Authorization", "Bearer " + providerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].versionNumber").value(initialVersion + 1))
                .andExpect(jsonPath("$[0].changeNote").value("Added latex allergy"));

        MockMultipartFile file = new MockMultipartFile(
                "file", "discharge-summary.txt", "text/plain",
                "Discharge Summary: Stable vitals, follow-up in 14 days.".getBytes(StandardCharsets.UTF_8));

        MvcResult uploadRes = mvc.perform(multipart("/api/documents/patient/" + pat1.getId())
                        .file(file)
                        .param("title", "Discharge Summary")
                        .header("Authorization", "Bearer " + providerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Discharge Summary"))
                .andExpect(jsonPath("$.sha256Checksum").isNotEmpty())
                .andReturn();

        String docId = mapper.readTree(uploadRes.getResponse().getContentAsString()).get("id").asString();
        mvc.perform(get("/api/documents/" + docId + "/download")
                        .header("Authorization", "Bearer " + providerToken))
                .andExpect(status().isOk())
                .andExpect(content().string("Discharge Summary: Stable vitals, follow-up in 14 days."));
    }
}
