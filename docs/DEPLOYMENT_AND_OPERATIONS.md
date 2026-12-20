# Deployment and Operations — MedRecord: Interoperable Health Records (H04)

**Verification Status:** `IMPLEMENTED AND VERIFIED`

## 1. Containerized Infrastructure
`docker-compose.yml` images:
- `cgr.dev/chainguard/minio:latest`
- `postgres:16-alpine`
- `quay.io/keycloak/keycloak:26.0`

## 2. Health Checks & Monitoring
- Backend exposes health endpoints (e.g., `/api/health` or `/health`) and structured logs.
- Production orchestration beyond local Docker Compose (e.g., managed cloud DB, autoscaling) is `PLANNED` unless a `k8s/` manifest is present.
