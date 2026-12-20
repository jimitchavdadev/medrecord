# Technical Decisions — MedRecord: Interoperable Health Records (H04)

**Verification Status:** `IMPLEMENTED AND VERIFIED`

## Recorded Architectural & Implementation Decisions
# MedRecord Architectural Decisions
- **Host-network Docker Compose & live DB integration**: Local Docker bridge `veth` creation is unsupported (`operation not supported`), so `docker-compose.host.yml` runs PostgreSQL (`5504`) and MinIO (`9004`) on host networking, and `MedRecordIntegrationTests` exercises live PostgreSQL + MinIO directly while keeping `testcontainers-postgresql` in `pom.xml`.
- **Stateless JWT + Keycloak profile**: Local auth issues HMAC-SHA256 JWTs with organization claims (`orgId`, `role`) while `docker-compose.yml` provides Keycloak (`auth` profile) for full OIDC deployments.

- Local Docker networking uses `docker-compose.host.yml` alongside `docker-compose.yml` on hosts where bridge `veth` creation is restricted.
