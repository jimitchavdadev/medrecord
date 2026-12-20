# Development and Setup — MedRecord: Interoperable Health Records (H04)

**Verification Status:** `IMPLEMENTED AND VERIFIED`

## 1. Environment Variables (`.env.example`)
- `POSTGRES_USER`
- `POSTGRES_PASSWORD`
- `POSTGRES_DB`
- `POSTGRES_PORT`
- `MINIO_ROOT_USER`
- `MINIO_ROOT_PASSWORD`
- `MINIO_PORT`
- `MINIO_CONSOLE_PORT`
- `MINIO_ENDPOINT`
- `MINIO_BUCKET`
- `KEYCLOAK_PORT`
- `KEYCLOAK_ADMIN`
- `KEYCLOAK_ADMIN_PASSWORD`
- `API_PORT`
- `JWT_SECRET`
- `WEB_PORT`
- `NUXT_PUBLIC_API_BASE`

## 2. Setup Instructions (from `README.md`)
# MedRecord: Interoperable Health Records

MedRecord makes authorised patient health information portable between participating healthcare providers with FHIR R4-oriented APIs, patient-controlled consent policies, immutable record versioning, MinIO document ingestion, and full access audit history.

## Technology Stack
- **Frontend**: Vue.js 3, Nuxt 3, TypeScript
- **Backend**: Spring Boot 4.2 (Java 17, Maven Wrapper), Spring Data JPA, Spring Security (JWT / Keycloak-compatible OIDC claims), MinIO S3 SDK
- **Data & Storage**: PostgreSQL 16 (`5504`), MinIO (`9004` / `9014`), Keycloak (`8084`, optional `auth` profile)
- **Testing**: JUnit 5, MockMvc, Testcontainers (PostgreSQL), Playwright

## Quick Start
```bash
cp .env.example .env
docker compose -f docker-compose.yml -f docker-compose.host.yml up -d postgres minio

cd backend
./mvnw spring-boot:run   # http://localhost:8104/api

cd ../frontend
npm install
npm run dev              # http://localhost:4104
```

## Demo Accounts (Password: `MedRecord!2026`)
- `provider@medrecord.local` (`PROVIDER`, `ORG-GENERAL-HOSP`)
- `partner@medrecord.local` (`EXTERNAL_PROVIDER`, `ORG-CITY-CLINIC`)
- `admin@medrecord.local` (`ADMIN`, `ORG-GENERAL-HOSP`)

