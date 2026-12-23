<script setup lang="ts">
import { onUnmounted, ref, watch } from 'vue'
import { supervision } from './api'
import type { Mandate, WorkItem } from './models'
const props = defineProps<{ projectId: string }>()
const t = {
  title: 'Investigation supervision',
  refresh: 'Refresh investigations',
  loading: 'Loading investigations…',
  unavailable: 'Investigations unavailable. Refresh to try again.',
  none: 'No investigations yet',
  lead: 'Lead:',
  work: 'Work',
  noWork: 'No work items',
  escalated: 'Escalated',
  overdue: 'Overdue',
  priority: 'Priority:',
  checkpoint: 'Checkpoint:',
  history: 'History',
  emptyHistory: 'No history',
  findings: 'Findings and decisions',
  noFindings: 'No findings',
  scope: 'Scope:',
  category: 'Category:',
  revision: 'Number:',
  provenance: 'Provenance:',
  objections: 'Objections:',
  evidence: 'Evidence:',
}
const mandates = ref<Mandate[]>([])
const loading = ref(false)
const error = ref(false)
let sequence = 0
function overdue(item: WorkItem): boolean {
  return (
    !!item.checkpointAt && Date.parse(item.checkpointAt) < Date.now() && item.state === 'ACTIVE'
  )
}
function label(value: string): string {
  return value.toLowerCase().replaceAll('_', ' ')
}
async function refresh(): Promise<void> {
  const current = ++sequence
  mandates.value = []
  error.value = false
  if (!props.projectId) {
    loading.value = false
    return
  }
  loading.value = true
  try {
    const result = await supervision(props.projectId)
    if (current === sequence) mandates.value = result
  } catch {
    if (current === sequence) error.value = true
  } finally {
    if (current === sequence) loading.value = false
  }
}
watch(() => props.projectId, refresh, { immediate: true })
onUnmounted(() => {
  sequence++
})
</script>
<template>
  <section v-if="projectId">
    <div class="heading">
      <h2>{{ t.title }}</h2>
      <button :disabled="loading" @click="refresh">{{ t.refresh }}</button>
    </div>
    <p v-if="loading" role="status">{{ t.loading }}</p>
    <p v-else-if="error" role="alert">{{ t.unavailable }}</p>
    <p v-else-if="!mandates.length">{{ t.none }}</p>
    <article v-for="mandate in mandates" :key="mandate.id">
      <h3>{{ mandate.title }}</h3>
      <p>{{ mandate.objective }}</p>
      <p>{{ t.lead }} {{ mandate.lead }}</p>
      <h4>{{ t.work }}</h4>
      <p v-if="!mandate.tasks.length">{{ t.noWork }}</p>
      <details v-for="item in mandate.tasks" :key="item.id">
        <summary>
          <strong>{{ item.title }}</strong> · {{ label(item.state) }} ·
          {{ item.holder || 'Unassigned' }}
          <span v-if="item.escalated" class="alert">· {{ t.escalated }}</span
          ><span v-if="overdue(item)" class="alert"> · {{ t.overdue }}</span>
        </summary>
        <p>{{ t.priority }} {{ item.priority }}</p>
        <p v-if="item.checkpointAt">
          {{ t.checkpoint }}
          <time :datetime="item.checkpointAt">{{
            new Date(item.checkpointAt).toLocaleString()
          }}</time>
        </p>
        <h5>{{ t.history }}</h5>
        <p v-if="!item.history.length">{{ t.emptyHistory }}</p>
        <ul>
          <li v-for="(entry, index) in item.history" :key="index">{{ entry }}</li>
        </ul>
      </details>
      <h4>{{ t.findings }}</h4>
      <p v-if="!mandate.findings.length">{{ t.noFindings }}</p>
      <details v-for="finding in mandate.findings" :key="finding.id">
        <summary>
          <strong>{{ finding.statement }}</strong> · {{ label(finding.decision) }}
        </summary>
        <p>
          {{ t.scope }} {{ finding.scope }} · {{ t.category }} {{ label(finding.category) }} ·
          {{ t.revision }}
          {{ finding.number }}
        </p>
        <p>
          {{ t.provenance }} {{ finding.provenance }} · {{ t.objections }} {{ finding.objections }}
        </p>
        <p v-if="finding.evidence">{{ t.evidence }} {{ finding.evidence }}</p>
      </details>
    </article>
  </section>
</template>
<style scoped>
.heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 1rem;
  flex-wrap: wrap;
}
article {
  overflow-wrap: anywhere;
  border-top: 1px solid var(--border);
  padding: 1rem 0;
}
details {
  border-top: 1px solid var(--border);
  padding: 0.6rem 0;
}
summary {
  cursor: pointer;
}
.alert {
  color: var(--error);
  font-weight: bold;
}
</style>
