# MedRecord — Interoperable Health Records & Consent Vault

![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2%20(Java%2017)-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Nuxt 3](https://img.shields.io/badge/Nuxt-3%20(Vue%203)-00DC82?style=flat-square&logo=nuxtdotjs&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=flat-square&logo=postgresql&logoColor=white)
![MinIO](https://img.shields.io/badge/MinIO-S3%20Document%20Vault-C72E49?style=flat-square&logo=minio&logoColor=white)

**MedRecord** is an interoperable electronic health record (EHR) exchange platform supporting **FHIR R4-oriented Patient & Bundle** modeling, **patient-controlled inter-organization consent policies**, **immutable clinical record versioning**, **MinIO S3 medical document storage**, and **org-scoped access audit trails**.

---

## Table of Contents

- [Real-World Problem & Value Proposition](#real-world-problem--value-proposition)
- [Key Capabilities](#key-capabilities)
- [Application Screenshots](#application-screenshots)
- [Technology Stack](#technology-stack)
- [System Architecture](#system-architecture)
- [Major Workflows](#major-workflows)
- [Core Modules & Directory Structure](#core-modules--directory-structure)
- [Database & Data Model Overview](#database--data-model-overview)
- [API & Integration Overview](#api--integration-overview)
- [Authentication & Security Approach](#authentication--security-approach)
- [Installation & Local Setup](#installation--local-setup)
- [Environment Configuration](#environment-configuration)
- [Running the Application](#running-the-application)
- [Running Automated Tests](#running-automated-tests)
- [Verification Results](#verification-results)
- [Limitations & Known Issues](#limitations--known-issues)
- [Development Roadmap](#development-roadmap)
- [Documentation Index](#documentation-index)
- [Contributing](#contributing)

---

## Real-World Problem & Value Proposition

Cross-hospital clinical referrals frequently suffer from fragmented PDFs, unverified fax transfers, and coarse all-or-nothing access controls. MedRecord solves this by combining:

- **Custodian-Enforced Consent Policies**: Only the patient's custodian organization (or `ADMIN`) can grant or revoke `READ`/`WRITE` consent for partner clinics—preventing cross-org IDOR escalation.
- **PHI Redaction on Unconsented Queries**: `GET /api/records` redacts `PatientSummary` (`RESTRICTED` / empty allergies) when an external provider lacks active consent.
- **Immutable Record Versioning & SHA-256 Document Vault**: Every clinical update appends an immutable `RecordVersion`, and binary attachments are stored in **MinIO** with sanitized object keys and `Content-Disposition` headers.

---

## Key Capabilities

| Capability | Description | Verification Status |
|---|---|---|
| **FHIR R4 Patient & Bundle Export** | Create patients and export structured FHIR R4 JSON `Bundle` payloads. | Verified (JUnit + Playwright E2E) |
| **Immutable Record Versioning** | Append versioned clinical notes & observations with full revision history. | Verified (JUnit + Playwright E2E) |
| **Consent Policy Engine** | Grant and revoke time-bound org-to-org `READ`/`WRITE` consent with custodian ownership checks (`403` on IDOR). | Verified (JUnit IDOR test + Playwright E2E) |
| **MinIO Medical Document Vault** | Upload and download clinical documents with SHA-256 checksums and sanitized filenames. | Verified (JUnit + MockMvc + Live MinIO) |
| **Org-Scoped Audit Trail** | Query recent clinical access and consent events scoped to the authenticated organization. | Verified (JUnit + Playwright E2E) |

---

## Application Screenshots

Screenshots captured from the live Nuxt 3 + Spring Boot + PostgreSQL + MinIO stack using headless Chromium:

| Organization Sign-In | Patient Registry & FHIR Controls |
|---|---|
| ![MedRecord Login](docs/assets/screenshots/login.png) | ![MedRecord Patient Registry](docs/assets/screenshots/patient-registry.png) |

| FHIR R4 Bundle & Record Versioning | Consent Policy Management |
|---|---|
| ![MedRecord FHIR Bundle](docs/assets/screenshots/fhir-bundle-versioning.png) | ![MedRecord Consent](docs/assets/screenshots/consent-management.png) |

| Mobile Responsive Layout (`390x844`) |
|---|
| ![MedRecord Mobile](docs/assets/screenshots/mobile-dashboard.png) |

---

## Technology Stack

- **Frontend**: Nuxt 3, Vue 3, TypeScript 5.7
- **Backend**: Spring Boot 4.2 (Java 17, Maven Wrapper), Spring Data JPA, Spring Security (JWT + optional Keycloak OIDC profile), MinIO Java S3 SDK
- **Data & Storage**: PostgreSQL 16 (`5504`), MinIO (`9004` / `9014`), Keycloak (`8084`, optional `auth` profile)
- **Testing**: JUnit 5, MockMvc, Testcontainers (PostgreSQL), Playwright (headless Chromium)

---

## System Architecture

```mermaid
flowchart LR
    UI["Nuxt 3 / Vue 3 UI (:4104)"] -->|REST + JWT Bearer| API["Spring Boot API (:8104/api)"]
    API -->|Spring Data JPA| PG[("PostgreSQL 16 (:5504)")]
    API -->|S3 Upload/Stream| MINIO[("MinIO Object Storage (:9004)")]
    KC["Keycloak 26 (:8084, optional auth profile)"] -.->|OIDC/JWT| API
```

---

## Major Workflows

1. **Patient Creation & FHIR Bundle Versioning**:
   - Custodian clinicians create a patient and save immutable `RecordVersion` snapshots; exporting renders a FHIR R4 `Bundle` containing `Patient` and clinical version entries.
2. **Cross-Org Consent Grant & Revocation**:
   - Custodian (`ORG-GENERAL-HOSP`) grants `READ` consent to `ORG-CITY-CLINIC`; partner queries succeed while active and return `403`/redacted summaries once revoked.

---

## Core Modules & Directory Structure

```text
medrecord/
├── backend/
│   ├── src/main/java/com/medrecord/
│   │   ├── auth/                    # JWT issuer, filter, BCrypt & demo users
│   │   ├── consent/                 # ConsentService (custodian-enforced) & controller
│   │   ├── record/                  # Patient, RecordVersion & FHIR R4 Bundle export
│   │   ├── document/                # MinIO upload/download & filename sanitization
│   │   └── audit/                   # Org-scoped AccessAuditLog controller
│   └── src/test/java/com/medrecord/ # JUnit + MockMvc + IDOR/PHI tests
├── frontend/
│   ├── app.vue                      # Main workspace shell
│   ├── components/                  # ConsentDocuments.vue, AuditVersions.vue
│   ├── types/medrecord.ts           # Shared TypeScript interfaces
│   └── e2e/medrecord.spec.ts        # Full Playwright E2E suite
├── docs/                            # Audit, architecture, security & test reports
├── docker-compose.yml               # Postgres, MinIO, optional Keycloak
└── docker-compose.host.yml          # Host-network override
```

---

## Database & Data Model Overview

JPA entities backed by PostgreSQL 16:
- `Patient` (`custodianOrgId`, demographics, allergies)
- `RecordVersion` (immutable clinical versions linked to `Patient`)
- `ConsentPolicy` (`patientId`, `granteeOrgId`, `scope`, `active`)
- `MedicalDocument` (`objectKey`, `sha256Checksum`, `contentType`)
- `AccessAuditLog` (`actorOrgId`, `action`, `resourceId`, `timestamp`)

---

## API & Integration Overview

- `GET /actuator/health` — Spring Boot health probe
- `POST /api/auth/login` — Issues JWT with `orgId` and role claims
- `GET /api/records`, `POST /api/records/patients`, `GET /api/records/patients/{id}/fhir-bundle`, `POST /api/records/patients/{id}/versions`
- `GET/POST /api/consents`, `POST /api/consents/{id}/revoke`
- `POST /api/documents/upload`, `GET /api/documents/{id}/download`
- `GET /api/audit`

---

## Authentication & Security Approach

- **Implemented Controls**: `BCryptPasswordEncoder`, stateless JWT with `orgId` + role claims, custodian ownership enforcement on consent mutations (`403` on cross-org IDOR), `PatientSummary` PHI redaction for unconsented orgs, sanitized MinIO keys & `Content-Disposition`, and RFC 7807 `ProblemDetail` error responses.
- **Demo Accounts** (Password: `MedRecord!2026`):
  - `provider@medrecord.local` (`PROVIDER`, `ORG-GENERAL-HOSP`)
  - `partner@medrecord.local` (`EXTERNAL_PROVIDER`, `ORG-CITY-CLINIC`)
  - `admin@medrecord.local` (`ADMIN`, `ORG-GENERAL-HOSP`)

---

## Installation & Local Setup

```bash
cp .env.example .env
docker compose -f docker-compose.yml -f docker-compose.host.yml up -d postgres minio

cd frontend && npm install && cd ..
```

---

## Environment Configuration

| Variable | Default | Description |
|---|---|---|
| `POSTGRES_PORT` | `5504` | PostgreSQL port |
| `MINIO_PORT` | `9004` | MinIO S3 API port |
| `MINIO_CONSOLE_PORT` | `9014` | MinIO Web Console port |
| `API_PORT` | `8104` | Spring Boot API port |
| `KEYCLOAK_PORT` | `8084` | Optional Keycloak OIDC port (`--profile auth`) |

---

## Running the Application

```bash
# Terminal 1: Spring Boot API (http://127.0.0.1:8104)
cd backend && ./mvnw spring-boot:run

# Terminal 2: Nuxt 3 frontend (http://127.0.0.1:4104)
cd frontend && npm run dev
```

---

## Running Automated Tests

```bash
# Backend JUnit 5 + MockMvc integration tests (use writable local Maven repo if needed)
cd backend && ./mvnw test package

# Frontend typecheck, Nuxt build, and Playwright E2E
cd ../frontend
npm run typecheck && npm run build
npm run test:e2e
```

---

## Verification Results

- **Backend JUnit Suite (`./mvnw test package`)**: `2/2` integration tests passed (including IDOR `403`, PHI redaction, consent lifecycle, and MinIO upload/download).
- **Frontend Build (`nuxt build`)**: Succeeded cleanly.
- **Playwright E2E (`medrecord.spec.ts`)**: `1/1` end-to-end scenario passed across desktop (`1440x900`), tablet (`768x1024`), and mobile (`390x844`) with zero horizontal overflow and zero console/page errors.
- **Audit Gate**: **D — Demonstration Ready** (see [FINAL_QUALITY_REPORT.md](docs/FINAL_QUALITY_REPORT.md)).

---

## Limitations & Known Issues

- **Schema Migrations**: Uses Hibernate `ddl-auto` rather than versioned Flyway/Liquibase migrations.
- **Client Token Storage**: JWT is stored in browser `localStorage`; production deployments should adopt `HttpOnly` cookies or a Keycloak BFF proxy.
- **Document Upload E2E**: Verified in JUnit/MockMvc against live MinIO, not yet exercised inside the Playwright browser script.
- **Audit Filtering**: `AuditController.recent()` filters org scope in memory rather than in JPQL.

---

## Development Roadmap

1. Introduce Flyway schema migrations and move audit org filtering into JPQL.
2. Add document upload/download steps to `medrecord.spec.ts` and a Patient Registry search bar.
3. Enable the Keycloak OIDC profile by default for production deployments.

---

## Documentation Index

- [Initial Audit Report](docs/AUDIT_REPORT.md) · [Feature Verification Matrix](docs/FEATURE_VERIFICATION_MATRIX.md) · [Defect Register](docs/DEFECT_REGISTER.md)
- [Security Audit](docs/SECURITY_AUDIT.md) · [Code Quality Report](docs/CODE_QUALITY_REPORT.md) · [E2E Test Report](docs/E2E_TEST_REPORT.md)
- [Remediation Report](docs/REMEDIATION_REPORT.md) · [Final Quality Report](docs/FINAL_QUALITY_REPORT.md)

---

## Contributing

1. Branch from `dev` (`git checkout -b feat/<topic>`).
2. Keep Java classes and Vue components modular (`<=200` lines where practical).
3. Run `./mvnw test` and `npm run test:e2e` before opening a pull request.

## License

Copyright 2026 Jimit Chavda. Licensed under the [Apache License, Version 2.0](LICENSE).
