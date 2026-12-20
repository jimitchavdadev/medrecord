# Codebase Guide — MedRecord: Interoperable Health Records (H04)

**Verification Status:** `IMPLEMENTED AND VERIFIED`

## 1. Directory & File Inventory
Total tracked source/config files (excluding `node_modules`, `.next`, `.git`, build caches): **55**

```text
.env
.env.example
.gitignore
CHANGELOG.md
DECISIONS.md
PROJECT_STATUS.md
README.md
TESTING.md
docker-compose.host.yml
docker-compose.yml
backend/.gitattributes
backend/.gitignore
backend/HELP.md
backend/mvnw
backend/mvnw.cmd
backend/pom.xml
backend/.mvn/wrapper/maven-wrapper.properties
backend/src/main/java/com/medrecord/MedrecordApiApplication.java
backend/src/main/java/com/medrecord/common/GlobalExceptionHandler.java
backend/src/main/java/com/medrecord/controller/AuditController.java
backend/src/main/java/com/medrecord/controller/ConsentController.java
backend/src/main/java/com/medrecord/controller/DocumentController.java
backend/src/main/java/com/medrecord/controller/HealthController.java
backend/src/main/java/com/medrecord/controller/PatientRecordController.java
backend/src/main/java/com/medrecord/domain/AccessAuditLog.java
backend/src/main/java/com/medrecord/domain/AccessAuditLogRepository.java
backend/src/main/java/com/medrecord/domain/ClinicalDocument.java
backend/src/main/java/com/medrecord/domain/ClinicalDocumentRepository.java
backend/src/main/java/com/medrecord/domain/ConsentPolicy.java
backend/src/main/java/com/medrecord/domain/ConsentPolicyRepository.java
backend/src/main/java/com/medrecord/domain/PatientRecord.java
backend/src/main/java/com/medrecord/domain/PatientRecordRepository.java
backend/src/main/java/com/medrecord/domain/RecordVersion.java
backend/src/main/java/com/medrecord/domain/RecordVersionRepository.java
backend/src/main/java/com/medrecord/security/AppUser.java
backend/src/main/java/com/medrecord/security/AppUserRepository.java
backend/src/main/java/com/medrecord/security/AuthController.java
backend/src/main/java/com/medrecord/security/JwtAuthFilter.java
backend/src/main/java/com/medrecord/security/JwtService.java
backend/src/main/java/com/medrecord/security/SecurityConfig.java
backend/src/main/java/com/medrecord/seed/DataSeeder.java
backend/src/main/java/com/medrecord/service/ConsentService.java
backend/src/main/java/com/medrecord/service/DocumentService.java
backend/src/main/java/com/medrecord/service/MinioStorageService.java
backend/src/main/java/com/medrecord/service/PatientRecordService.java
backend/src/main/resources/application.properties
backend/src/main/resources/application.yml
backend/src/test/java/com/medrecord/MedRecordIntegrationTests.java
frontend/app.vue
frontend/nuxt.config.ts
frontend/package-lock.json
frontend/package.json
frontend/playwright.config.ts
frontend/tsconfig.json
frontend/e2e/medrecord.spec.ts
```

## 2. Entry Points & Key Files
- **Frontend entry/pages:**
- None detected in static file scan.
- **Test suites:**
- `frontend/e2e/medrecord.spec.ts`

## 3. Dependency Management
- **Backend packages:** spring-boot/java
- **Frontend packages:** @playwright/test, nuxt, typescript, vue, vue-router
