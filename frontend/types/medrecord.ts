export interface AuthSession {
  accessToken: string;
  email: string;
  fullName: string;
  role: string;
  orgId: string;
  orgName: string;
}

export interface PatientRecord {
  id: string;
  fhirId: string;
  givenName: string;
  familyName: string;
  birthDate: string;
  gender: string;
  bloodType: string;
  allergiesJson: string;
  conditionsJson: string;
  medicationsJson: string;
  custodianOrgId: string;
  currentVersion: number;
  updatedAt: string;
}

export interface RecordVersion {
  id: string;
  versionNumber: number;
  changeNote: string;
  authoredByEmail: string;
  authoredByOrg: string;
  createdAt: string;
}

export interface ConsentPolicy {
  id: string;
  granteeOrgId: string;
  granteeOrgName: string;
  scope: string;
  status: string;
  expiresAt: string;
  grantedByEmail: string;
}

export interface ClinicalDocument {
  id: string;
  fhirDocumentId: string;
  title: string;
  contentType: string;
  sizeBytes: number;
  sha256Checksum: string;
  uploadedByEmail: string;
  createdAt: string;
}

export interface AccessAuditLog {
  id: string;
  fhirPatientId: string;
  actorEmail: string;
  actorOrgId: string;
  action: string;
  decision: 'ALLOWED' | 'DENIED';
  reason: string;
  createdAt: string;
}
