<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';

interface AuthSession {
  accessToken: string;
  email: string;
  fullName: string;
  role: string;
  orgId: string;
  orgName: string;
}

interface PatientRecord {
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

interface RecordVersion {
  id: string;
  versionNumber: number;
  changeNote: string;
  authoredByEmail: string;
  authoredByOrg: string;
  createdAt: string;
}

interface ConsentPolicy {
  id: string;
  granteeOrgId: string;
  granteeOrgName: string;
  scope: string;
  status: string;
  expiresAt: string;
  grantedByEmail: string;
}

interface ClinicalDocument {
  id: string;
  fhirDocumentId: string;
  title: string;
  contentType: string;
  sizeBytes: number;
  sha256Checksum: string;
  uploadedByEmail: string;
  createdAt: string;
}

interface AccessAuditLog {
  id: string;
  fhirPatientId: string;
  actorEmail: string;
  actorOrgId: string;
  action: string;
  decision: 'ALLOWED' | 'DENIED';
  reason: string;
  createdAt: string;
}

const config = useRuntimeConfig();
const apiBase = config.public.apiBase as string;

const session = ref<AuthSession | null>(null);
const loginEmail = ref('provider@medrecord.local');
const loginPassword = ref('MedRecord!2026');
const statusBanner = ref('');
const errorBanner = ref('');

const patients = ref<PatientRecord[]>([]);
const selectedPatient = ref<PatientRecord | null>(null);
const versions = ref<RecordVersion[]>([]);
const consents = ref<ConsentPolicy[]>([]);
const documents = ref<ClinicalDocument[]>([]);
const audits = ref<AccessAuditLog[]>([]);
const fhirPreview = ref<string>('');

const newPatient = ref({
  givenName: '',
  familyName: '',
  birthDate: '1990-05-15',
  gender: 'female',
  bloodType: 'A+',
  allergies: 'None',
  conditions: 'Routine Checkup',
  medications: 'Vitamin D3',
});

const editForm = ref({
  bloodType: '',
  allergies: '',
  conditions: '',
  medications: '',
  changeNote: '',
});

const consentForm = ref({
  granteeOrgId: 'ORG-CITY-CLINIC',
  granteeOrgName: 'City Diagnostic Clinic',
  scope: 'READ',
  validDays: 30,
});

const docTitle = ref('');
const docFile = ref<File | null>(null);

const headers = computed(() =>
  session.value ? { Authorization: `Bearer ${session.value.accessToken}` } : {},
);

async function apiFetch<T>(path: string, opts: RequestInit = {}): Promise<T> {
  const res = await fetch(`${apiBase}${path}`, {
    ...opts,
    headers: {
      ...headers.value,
      ...(opts.headers || {}),
    },
  });
  if (!res.ok) {
    let detail = `Request failed (${res.status})`;
    try {
      const body = await res.json();
      detail = body.detail || body.message || detail;
    } catch {
      // ignore
    }
    throw new Error(detail);
  }
  return res.json() as Promise<T>;
}

async function login(email?: string) {
  errorBanner.value = '';
  statusBanner.value = '';
  try {
    const targetEmail = email || loginEmail.value;
    const data = await apiFetch<AuthSession>('/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: targetEmail, password: loginPassword.value }),
    });
    session.value = data;
    localStorage.setItem('medrecord_session', JSON.stringify(data));
    statusBanner.value = `Signed in as ${data.fullName} (${data.orgId})`;
    await refreshDashboard();
  } catch (e: unknown) {
    errorBanner.value = e instanceof Error ? e.message : 'Login failed';
  }
}

function logout() {
  session.value = null;
  selectedPatient.value = null;
  localStorage.removeItem('medrecord_session');
  statusBanner.value = 'Signed out';
}

async function refreshDashboard() {
  if (!session.value) return;
  try {
    const [recs, logs] = await Promise.all([
      apiFetch<PatientRecord[]>('/records'),
      apiFetch<AccessAuditLog[]>('/audit'),
    ]);
    patients.value = recs;
    audits.value = logs;
    if (selectedPatient.value) {
      const stillThere = recs.find((r) => r.id === selectedPatient.value?.id);
      if (stillThere) await selectPatient(stillThere);
    } else if (recs.length > 0) {
      await selectPatient(recs[0]);
    }
  } catch (e: unknown) {
    errorBanner.value = e instanceof Error ? e.message : 'Failed to load dashboard';
  }
}

async function selectPatient(pat: PatientRecord) {
  errorBanner.value = '';
  fhirPreview.value = '';
  try {
    const full = await apiFetch<PatientRecord>(`/records/${pat.id}`);
    selectedPatient.value = full;
    editForm.value = {
      bloodType: full.bloodType,
      allergies: JSON.parse(full.allergiesJson).join(', '),
      conditions: JSON.parse(full.conditionsJson).join(', '),
      medications: JSON.parse(full.medicationsJson).join(', '),
      changeNote: '',
    };
    const [vers, cons, docs, logs] = await Promise.all([
      apiFetch<RecordVersion[]>(`/records/${pat.id}/versions`),
      apiFetch<ConsentPolicy[]>(`/consents/patient/${pat.id}`),
      apiFetch<ClinicalDocument[]>(`/documents/patient/${pat.id}`),
      apiFetch<AccessAuditLog[]>('/audit'),
    ]);
    versions.value = vers;
    consents.value = cons;
    documents.value = docs;
    audits.value = logs;
  } catch (e: unknown) {
    selectedPatient.value = pat;
    versions.value = [];
    documents.value = [];
    consents.value = await apiFetch<ConsentPolicy[]>(`/consents/patient/${pat.id}`).catch(() => []);
    audits.value = await apiFetch<AccessAuditLog[]>('/audit').catch(() => []);
    errorBanner.value = e instanceof Error ? e.message : 'Access denied';
  }
}

async function createPatient() {
  errorBanner.value = '';
  try {
    const created = await apiFetch<PatientRecord>('/records', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        givenName: newPatient.value.givenName,
        familyName: newPatient.value.familyName,
        birthDate: newPatient.value.birthDate,
        gender: newPatient.value.gender,
        bloodType: newPatient.value.bloodType,
        allergies: newPatient.value.allergies.split(',').map((s) => s.trim()).filter(Boolean),
        conditions: newPatient.value.conditions.split(',').map((s) => s.trim()).filter(Boolean),
        medications: newPatient.value.medications.split(',').map((s) => s.trim()).filter(Boolean),
      }),
    });
    statusBanner.value = `Created FHIR Patient ${created.fhirId}`;
    newPatient.value.givenName = '';
    newPatient.value.familyName = '';
    await refreshDashboard();
    await selectPatient(created);
  } catch (e: unknown) {
    errorBanner.value = e instanceof Error ? e.message : 'Create failed';
  }
}

async function updateRecord() {
  if (!selectedPatient.value) return;
  errorBanner.value = '';
  try {
    const updated = await apiFetch<PatientRecord>(`/records/${selectedPatient.value.id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        bloodType: editForm.value.bloodType,
        allergies: editForm.value.allergies.split(',').map((s) => s.trim()).filter(Boolean),
        conditions: editForm.value.conditions.split(',').map((s) => s.trim()).filter(Boolean),
        medications: editForm.value.medications.split(',').map((s) => s.trim()).filter(Boolean),
        changeNote: editForm.value.changeNote || 'Clinical update',
      }),
    });
    statusBanner.value = `Updated ${updated.fhirId} to v${updated.currentVersion}`;
    await selectPatient(updated);
  } catch (e: unknown) {
    errorBanner.value = e instanceof Error ? e.message : 'Update failed';
  }
}

async function grantConsent() {
  if (!selectedPatient.value) return;
  errorBanner.value = '';
  try {
    await apiFetch(`/consents/patient/${selectedPatient.value.id}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(consentForm.value),
    });
    statusBanner.value = `Granted ${consentForm.value.scope} consent to ${consentForm.value.granteeOrgId}`;
    await selectPatient(selectedPatient.value);
  } catch (e: unknown) {
    errorBanner.value = e instanceof Error ? e.message : 'Grant consent failed';
  }
}

async function revokeConsent(consentId: string) {
  if (!selectedPatient.value) return;
  errorBanner.value = '';
  try {
    await apiFetch(`/consents/${consentId}/revoke`, { method: 'PATCH' });
    statusBanner.value = 'Consent revoked';
    await selectPatient(selectedPatient.value);
  } catch (e: unknown) {
    errorBanner.value = e instanceof Error ? e.message : 'Revoke failed';
  }
}

function onFileChange(event: Event) {
  const target = event.target as HTMLInputElement;
  docFile.value = target.files?.[0] || null;
}

async function uploadDocument() {
  if (!selectedPatient.value || !docFile.value) return;
  errorBanner.value = '';
  try {
    const form = new FormData();
    form.append('file', docFile.value);
    if (docTitle.value.trim()) form.append('title', docTitle.value.trim());
    const uploaded = await apiFetch<ClinicalDocument>(`/documents/patient/${selectedPatient.value.id}`, {
      method: 'POST',
      body: form,
    });
    statusBanner.value = `Ingested ${uploaded.title} (${uploaded.fhirDocumentId})`;
    docTitle.value = '';
    docFile.value = null;
    await selectPatient(selectedPatient.value);
  } catch (e: unknown) {
    errorBanner.value = e instanceof Error ? e.message : 'Upload failed';
  }
}

async function loadFhirBundle() {
  if (!selectedPatient.value) return;
  errorBanner.value = '';
  try {
    const bundle = await apiFetch<Record<string, unknown>>(`/fhir/Patient/${selectedPatient.value.fhirId}/$everything`);
    fhirPreview.value = JSON.stringify(bundle, null, 2);
    audits.value = await apiFetch<AccessAuditLog[]>('/audit');
  } catch (e: unknown) {
    errorBanner.value = e instanceof Error ? e.message : 'FHIR export denied';
    audits.value = await apiFetch<AccessAuditLog[]>('/audit').catch(() => []);
  }
}

onMounted(() => {
  const saved = localStorage.getItem('medrecord_session');
  if (saved) {
    try {
      session.value = JSON.parse(saved);
      void refreshDashboard();
    } catch {
      localStorage.removeItem('medrecord_session');
    }
  }
});
</script>

<template>
  <div class="shell">
    <header class="topbar">
      <div>
        <h1>MedRecord: Interoperable Health Records</h1>
        <p class="subtitle">FHIR R4 Portability · Consent Policies · Record Versioning · MinIO Document Vault · Access Audit</p>
      </div>
      <div class="actions">
        <span v-if="statusBanner" class="pill ok">{{ statusBanner }}</span>
        <span v-if="errorBanner" class="pill err">{{ errorBanner }}</span>
        <template v-if="session">
          <span class="pill info">{{ session.fullName }} · {{ session.orgId }} ({{ session.role }})</span>
          <button type="button" class="btn-outline" @click="logout">Sign Out</button>
        </template>
      </div>
    </header>

    <section v-if="!session" class="card login-box">
      <h2>Provider &amp; Partner Sign-In</h2>
      <div class="row">
        <input v-model="loginEmail" name="email" placeholder="Email" />
        <input v-model="loginPassword" name="password" type="password" placeholder="Password" />
        <button type="button" class="btn" @click="login()">Sign In</button>
      </div>
      <div class="quick-btns">
        <button type="button" class="btn-outline" @click="login('provider@medrecord.local')">Demo: Metro General (Custodian)</button>
        <button type="button" class="btn-outline" @click="login('partner@medrecord.local')">Demo: City Clinic (External Partner)</button>
      </div>
    </section>

    <main v-else class="grid-main">
      <aside class="card">
        <h2>Patient Registry ({{ patients.length }})</h2>
        <div
          v-for="p in patients"
          :key="p.id"
          class="patient-item"
          :class="{ active: selectedPatient?.id === p.id }"
          @click="selectPatient(p)"
        >
          <strong>{{ p.givenName }} {{ p.familyName }}</strong>
          <div class="meta">{{ p.fhirId }} · v{{ p.currentVersion }} · {{ p.custodianOrgId }}</div>
        </div>

        <hr />
        <h3>Register Patient</h3>
        <form @submit.prevent="createPatient">
          <input v-model="newPatient.givenName" name="givenName" required placeholder="Given name" />
          <input v-model="newPatient.familyName" name="familyName" required placeholder="Family name" />
          <input v-model="newPatient.birthDate" name="birthDate" required placeholder="YYYY-MM-DD" />
          <div class="row">
            <select v-model="newPatient.gender" name="gender">
              <option value="female">female</option>
              <option value="male">male</option>
              <option value="other">other</option>
            </select>
            <input v-model="newPatient.bloodType" name="bloodType" required placeholder="Blood type" />
          </div>
          <input v-model="newPatient.allergies" placeholder="Allergies (comma-separated)" />
          <input v-model="newPatient.conditions" placeholder="Conditions (comma-separated)" />
          <input v-model="newPatient.medications" placeholder="Medications (comma-separated)" />
          <button type="submit" class="btn full">Create FHIR Patient</button>
        </form>
      </aside>

      <section v-if="selectedPatient" class="workspace">
        <div class="card">
          <div class="header-row">
            <h2>{{ selectedPatient.givenName }} {{ selectedPatient.familyName }} ({{ selectedPatient.fhirId }})</h2>
            <button type="button" class="btn" @click="loadFhirBundle">Export FHIR R4 Bundle</button>
          </div>
          <p class="meta">Custodian: {{ selectedPatient.custodianOrgId }} · Version v{{ selectedPatient.currentVersion }} · DOB {{ selectedPatient.birthDate }}</p>

          <form class="edit-grid" @submit.prevent="updateRecord">
            <label>Blood Type <input v-model="editForm.bloodType" /></label>
            <label>Allergies <input v-model="editForm.allergies" /></label>
            <label>Conditions <input v-model="editForm.conditions" /></label>
            <label>Medications <input v-model="editForm.medications" /></label>
            <label>Change Note <input v-model="editForm.changeNote" name="changeNote" placeholder="Reason for update" /></label>
            <button type="submit" class="btn">Save New Version</button>
          </form>

          <pre v-if="fhirPreview" class="fhir-pre">{{ fhirPreview }}</pre>
        </div>

        <div class="two-col">
          <div class="card">
            <h3>Consent &amp; Access Policies ({{ consents.length }})</h3>
            <div v-for="c in consents" :key="c.id" class="list-row">
              <div>
                <strong>{{ c.granteeOrgName }}</strong> ({{ c.granteeOrgId }})
                <div class="meta">Scope: {{ c.scope }} · Status: {{ c.status }}</div>
              </div>
              <button v-if="c.status === 'ACTIVE'" type="button" class="btn-outline danger" @click="revokeConsent(c.id)">Revoke</button>
            </div>
            <form class="mini-form" @submit.prevent="grantConsent">
              <input v-model="consentForm.granteeOrgId" placeholder="Grantee Org ID" />
              <input v-model="consentForm.granteeOrgName" placeholder="Grantee Org Name" />
              <div class="row">
                <select v-model="consentForm.scope">
                  <option value="READ">READ</option>
                  <option value="EXPORT">EXPORT</option>
                  <option value="FULL">FULL</option>
                </select>
                <input v-model.number="consentForm.validDays" type="number" min="1" />
              </div>
              <button type="submit" class="btn-outline full">Grant Consent</button>
            </form>
          </div>

          <div class="card">
            <h3>Clinical Documents ({{ documents.length }})</h3>
            <div v-for="d in documents" :key="d.id" class="list-row">
              <div>
                <strong>{{ d.title }}</strong> ({{ d.fhirDocumentId }})
                <div class="meta">{{ d.sizeBytes }}B · SHA256: {{ d.sha256Checksum.slice(0, 12) }}…</div>
              </div>
            </div>
            <form class="mini-form" @submit.prevent="uploadDocument">
              <input v-model="docTitle" placeholder="Document title" />
              <input type="file" @change="onFileChange" />
              <button type="submit" class="btn-outline full">Upload to MinIO Vault</button>
            </form>
          </div>
        </div>

        <div class="two-col">
          <div class="card">
            <h3>Record Version History ({{ versions.length }})</h3>
            <div v-for="v in versions" :key="v.id" class="list-row">
              <div>
                <strong>v{{ v.versionNumber }}</strong> — {{ v.changeNote }}
                <div class="meta">{{ v.authoredByEmail }} · {{ v.authoredByOrg }}</div>
              </div>
            </div>
          </div>

          <div class="card">
            <h3>Access Audit Trail ({{ audits.length }})</h3>
            <div v-for="a in audits.slice(0, 10)" :key="a.id" class="list-row">
              <div>
                <strong>{{ a.action }}</strong> ({{ a.fhirPatientId }}) — {{ a.actorOrgId }}
                <div class="meta">{{ a.reason }}</div>
              </div>
              <span class="pill" :class="a.decision === 'ALLOWED' ? 'ok' : 'err'">{{ a.decision }}</span>
            </div>
          </div>
        </div>
      </section>
    </main>
  </div>
</template>

<style scoped>
.shell { max-width: 1240px; margin: 0 auto; padding: 24px; font-family: system-ui, -apple-system, sans-serif; color: #0f172a; }
.topbar { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 20px; }
.subtitle { margin: 4px 0 0; color: #475569; font-size: 13px; }
.actions { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; }
.card { background: #fff; border: 1px solid #e2e8f0; border-radius: 12px; padding: 16px; }
.login-box { max-width: 640px; margin: 40px auto; }
.grid-main { display: grid; grid-template-columns: 300px 1fr; gap: 16px; align-items: start; }
.workspace { display: flex; flex-direction: column; gap: 16px; }
.two-col { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.header-row { display: flex; justify-content: space-between; align-items: center; gap: 12px; }
.patient-item { padding: 10px; border-radius: 8px; cursor: pointer; border: 1px solid transparent; margin-bottom: 6px; }
.patient-item.active { background: #f0fdfa; border-color: #0d9488; }
.list-row { display: flex; justify-content: space-between; align-items: center; padding: 8px 0; border-bottom: 1px solid #f1f5f9; font-size: 13px; gap: 8px; }
.meta { font-size: 11px; color: #64748b; }
input, select { width: 100%; box-sizing: border-box; padding: 8px 10px; border: 1px solid #cbd5e1; border-radius: 8px; margin-bottom: 8px; font-size: 13px; }
.row { display: flex; gap: 8px; }
.quick-btns { display: flex; gap: 8px; flex-wrap: wrap; margin-top: 8px; }
.edit-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin-top: 12px; }
.edit-grid label { font-size: 12px; color: #475569; }
.mini-form { margin-top: 12px; padding-top: 12px; border-top: 1px solid #e2e8f0; }
.btn { background: #0f766e; color: #fff; border: none; border-radius: 8px; padding: 8px 14px; font-weight: 600; cursor: pointer; }
.btn-outline { background: #fff; color: #0f766e; border: 1px solid #0f766e; border-radius: 8px; padding: 6px 12px; font-weight: 600; cursor: pointer; }
.btn-outline.danger { color: #be123c; border-color: #fda4af; }
.full { width: 100%; }
.pill { padding: 4px 10px; border-radius: 999px; font-size: 11px; font-weight: 700; }
.pill.ok { background: #ccfbf1; color: #115e59; }
.pill.err { background: #ffe4e6; color: #be123c; }
.pill.info { background: #e0f2fe; color: #0369a1; }
.fhir-pre { background: #0f172a; color: #e2e8f0; padding: 12px; border-radius: 8px; font-size: 11px; max-height: 240px; overflow: auto; margin-top: 12px; }
</style>
