# API and Integrations — MedRecord: Interoperable Health Records (H04)

**Verification Status:** `IMPLEMENTED AND VERIFIED`

## 1. API Architecture
JSON-over-HTTP REST API serving the frontend application and automated test clients.

## 2. Detected Endpoints
- `GET /patient/{patientId}`
- `POST /patient/{patientId}`
- `PATCH /{consentId}/revoke`
- `GET /{documentId}/download`
- `GET /api/records`
- `GET /api/records/{id}`
- `POST /api/records`
- `PUT /api/records/{id}`
- `GET /api/records/{id}/versions`
- `GET /api/fhir/Patient/{fhirId}`
- `GET /api/fhir/Patient/{fhirId}/$everything`
- `GET /api/fhir/Patient/{fhirId}/export`
- `POST /login`
- `GET /me`

## 3. Validation & Error Responses
- Malformed JSON or missing required parameters return `400 Bad Request` or `422 Unprocessable Entity`.
- Missing resources return `404 Not Found`.
