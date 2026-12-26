<script setup lang="ts">
import { ref } from 'vue';
import type { ClinicalDocument, ConsentPolicy } from '~/types/medrecord';

defineProps<{
  consents: ConsentPolicy[];
  documents: ClinicalDocument[];
}>();

const emit = defineEmits<{
  grantConsent: [payload: { granteeOrgId: string; granteeOrgName: string; scope: string; validDays: number }];
  revokeConsent: [consentId: string];
  uploadDocument: [payload: { title: string; file: File }];
}>();

const consentForm = ref({
  granteeOrgId: 'ORG-CITY-CLINIC',
  granteeOrgName: 'City Diagnostic Clinic',
  scope: 'READ',
  validDays: 30,
});
const docTitle = ref('');
const docFile = ref<File | null>(null);

function onFileChange(event: Event) {
  const target = event.target as HTMLInputElement;
  docFile.value = target.files?.[0] || null;
}

function submitUpload() {
  if (!docFile.value) return;
  emit('uploadDocument', { title: docTitle.value.trim(), file: docFile.value });
  docTitle.value = '';
  docFile.value = null;
}
</script>

<template>
  <div class="two-col">
    <div class="card">
      <h3>Consent &amp; Access Policies ({{ consents.length }})</h3>
      <div v-for="c in consents" :key="c.id" class="list-row">
        <div>
          <strong>{{ c.granteeOrgName }}</strong> ({{ c.granteeOrgId }})
          <div class="meta">Scope: {{ c.scope }} · Status: {{ c.status }}</div>
        </div>
        <button v-if="c.status === 'ACTIVE'" type="button" class="btn-outline danger" @click="emit('revokeConsent', c.id)">Revoke</button>
      </div>
      <form class="mini-form" @submit.prevent="emit('grantConsent', consentForm)">
        <input v-model="consentForm.granteeOrgId" aria-label="Grantee Org ID" placeholder="Grantee Org ID" />
        <input v-model="consentForm.granteeOrgName" aria-label="Grantee Org Name" placeholder="Grantee Org Name" />
        <div class="row">
          <select v-model="consentForm.scope" aria-label="Consent scope">
            <option value="READ">READ</option>
            <option value="EXPORT">EXPORT</option>
            <option value="FULL">FULL</option>
          </select>
          <input v-model.number="consentForm.validDays" aria-label="Valid days" type="number" min="1" />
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
      <form class="mini-form" @submit.prevent="submitUpload">
        <input v-model="docTitle" aria-label="Document title" placeholder="Document title" />
        <input type="file" aria-label="Document file" @change="onFileChange" />
        <button type="submit" class="btn-outline full">Upload to MinIO Vault</button>
      </form>
    </div>
  </div>
</template>
