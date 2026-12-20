# Database and Data Model — MedRecord: Interoperable Health Records (H04)

**Verification Status:** `IMPLEMENTED AND VERIFIED`

## 1. Database Technology
- Infrastructure images: cgr.dev/chainguard/minio:latest, postgres:16-alpine, quay.io/keycloak/keycloak:26.0

## 2. Detected Entities / Tables
- Schema entities defined inline or via migrations; inspect source models for full column definitions.

## 3. Entity Relationship Diagram
```mermaid
erDiagram
    DATA_STORE {
        string status "See source models"
    }
```

## 4. Migrations & Seed Data
- Schema creation and seed data are executed during service startup or via project migration commands documented in `DEVELOPMENT_AND_SETUP.md`.
