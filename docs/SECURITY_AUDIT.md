# Security Audit — MedRecord

- **Verified Controls:** Stateless Spring Security JWT filter, `BCryptPasswordEncoder`, custodian-only consent grant/revoke enforcement (`403` verified), PHI redaction on list endpoint (`RESTRICTED`), org-scoped audit trail, MinIO filename & `Content-Disposition` sanitization, parameterized Spring Data JPA queries, explicit CORS origins (`localhost:4104`).
- **Unresolved Risks:** `localStorage` JWT storage; static dev `JWT_SECRET` fallback; no login rate limiting.
