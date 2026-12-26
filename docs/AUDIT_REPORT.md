# Independent Software Engineering Audit Report — MedRecord

**Audit Date:** 2026-12-26  
**Branch Audited:** `dev` (commit `f8cff3e`) → remediated on `audit/remediation`  
**Scope:** Full-stack discovery, Spring Boot 4.2/JPA/MinIO/Nuxt 3 verification, consent/IDOR security audit, and remediation.

## Executive Summary & Baseline Condition
MedRecord implements FHIR R4 patient records, immutable `RecordVersion` history, `ConsentPolicy` enforcement on individual `GET` endpoints, MinIO S3 document storage with SHA-256 checksums, and `AccessAuditLog` persistence. However, adversarial code & security auditing uncovered severe authorization and modularity defects:
1. **Consent Grant/Revoke IDOR Bypass (`P0`):** `ConsentService.grant` and `ConsentService.revoke` never verified that the caller belonged to the patient's custodian organization (`custodianOrgId`) or held `ADMIN` role. Any authenticated external partner (`ORG-CITY-CLINIC`) could grant itself `FULL` consent on any unconsented patient.
2. **Unredacted PHI on `GET /api/records` & Unfiltered Audit Logs (`P1`):** `PatientRecordService.listAll()` returned full `bloodType`, `allergiesJson`, `conditionsJson`, and `medicationsJson` for all patients regardless of consent, and `AuditController` exposed all organizations' audit logs.
3. **Unchecked Consent List & Unsanitized Document Filenames (`P2`):** `ConsentService.listForPatient` exposed all consent policies to external partners; `DocumentService` and `DocumentController` used unsanitized filenames in S3 keys and `Content-Disposition` headers.
4. **531-Line Monolithic `app.vue` & Missing Mobile Responsive Breakpoints (`P2`):** Exceeded the 200-line guideline and lacked `@media` grid collapse.
