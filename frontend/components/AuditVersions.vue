<script setup lang="ts">
import type { AccessAuditLog, RecordVersion } from '~/types/medrecord';

defineProps<{
  versions: RecordVersion[];
  audits: AccessAuditLog[];
}>();
</script>

<template>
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
</template>
