# System Architecture — MedRecord: Interoperable Health Records (H04)

**Verification Status:** `IMPLEMENTED AND VERIFIED`

## 1. Architectural Style
MedRecord: Interoperable Health Records follows a decoupled client-server architecture with a dedicated API backend, persistent datastore(s), and an interactive frontend client.

## 2. High-Level Architecture Diagram
```mermaid
flowchart LR
    User["User / Operator"] --> UI["Frontend Client (@playwright/test, nuxt, typescript)"]
    UI -->|HTTP / JSON| API["Backend Service (spring-boot/java)"]
    API --> DB["Data Store (cgr.dev/chainguard/minio:latest, postgres:16-alpine, quay.io/keycloak/keycloak:26.0)"]
```

## 3. Component Responsibilities
- **Frontend:** Located in `frontend/`, handles user workflows, forms, and live API state rendering.
- **Backend API:** Exposes REST/HTTP endpoints (14 detected) and executes domain logic.
- **Database & Infrastructure:** Provisioned via `docker-compose.yml` (cgr.dev/chainguard/minio:latest, postgres:16-alpine, quay.io/keycloak/keycloak:26.0).

## 4. Error Handling & Recovery
- Input validation errors return HTTP `400` / `422` JSON responses.
- Database schema initialization is idempotent on startup or migration execution.
