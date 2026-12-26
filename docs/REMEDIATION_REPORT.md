# Remediation Report — MedRecord

1. Fixed P0 consent IDOR in `ConsentService.java` (`grant`/`revoke` now enforce custodian org or `ADMIN` role; `listForPatient` scopes external partners to their own active policies).
2. Added `PatientSummary` PHI redaction in `PatientRecordService.listAll(actor)` and org-scoped filtering in `AuditController`.
3. Sanitized document filenames in `DocumentService` and `DocumentController`.
4. Refactored `frontend/app.vue` into modular Vue components with responsive `@media (max-width: 900px)` CSS.
5. Added IDOR/PHI regression assertions to `MedRecordIntegrationTests.java` and expanded `medrecord.spec.ts`.
