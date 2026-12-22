<script setup lang="ts">
import { reactive } from 'vue'
import type { Enrollment, Named, Project, Session } from './models'

defineProps<{
  enrollments: Enrollment[]
  sessions: Session[]
  projects: Project[]
  researchers: Named[]
  busy: boolean
}>()
const emit = defineEmits<{
  approve: [id: string, researcherId: string, projectId: string]
  revoke: [id: string]
}>()
const researcherIds = reactive<Record<string, string>>({})
const projectIds = reactive<Record<string, string>>({})
const text = {
  pending: 'Pending',
  approved: 'Approved',
  expired: 'Expired',
  revoked: 'Revoked',
  requests: 'Enrollment requests',
  sessions: 'Sessions',
  researcher: 'Researcher',
  project: 'Project',
  approve: 'Approve',
  revoke: 'Revoke',
  none: 'None',
  expires: 'Expires',
  pairing: 'Pairing identifier',
  sessionId: 'Session identifier',
}
function isExpired(date: string): boolean {
  return Date.parse(date) <= Date.now()
}
function name(items: Named[], id: string): string {
  return items.find((item) => item.id === id)?.name ?? id
}
</script>

<template>
  <section>
    <h2>{{ text.requests }}</h2>
    <p v-if="!enrollments.length">{{ text.none }}</p>
    <article v-for="request in enrollments" :key="request.id">
      <h3>{{ request.label }}</h3>
      <p>{{ isExpired(request.expiresAt) ? text.expired : text.pending }}</p>
      <p>
        {{ text.pairing }}: <code>{{ request.id }}</code>
      </p>
      <p>
        {{ text.expires }}:
        <time :datetime="request.expiresAt">{{
          new Date(request.expiresAt).toLocaleString()
        }}</time>
      </p>
      <template v-if="!isExpired(request.expiresAt)">
        <label
          >{{ text.project }}
          <select v-model="projectIds[request.id]" @change="researcherIds[request.id] = ''">
            <option value="">{{ text.none }}</option>
            <option v-for="project in projects" :key="project.id" :value="project.id">
              {{ project.name }}
            </option>
          </select>
        </label>
        <label
          >{{ text.researcher }}
          <select v-model="researcherIds[request.id]">
            <option value="">{{ text.none }}</option>
            <option
              v-for="researcher in researchers.filter((person) =>
                projects
                  .find((project) => project.id === projectIds[request.id])
                  ?.researcherIds.includes(person.id),
              )"
              :key="researcher.id"
              :value="researcher.id"
            >
              {{ researcher.name }}
            </option>
          </select>
        </label>
        <button
          :disabled="busy || !researcherIds[request.id] || !projectIds[request.id]"
          @click="emit('approve', request.id, researcherIds[request.id]!, projectIds[request.id]!)"
        >
          {{ text.approve }}
        </button>
      </template>
    </article>
  </section>
  <section>
    <h2>{{ text.sessions }}</h2>
    <p v-if="!sessions.length">{{ text.none }}</p>
    <article v-for="session in sessions" :key="session.id">
      <h3>{{ session.label }}</h3>
      <p>
        {{ text.sessionId }}: <code>{{ session.id }}</code>
      </p>
      <p>{{ session.revoked ? text.revoked : text.approved }}</p>
      <p>{{ name(researchers, session.researcherId) }} · {{ name(projects, session.projectId) }}</p>
      <button v-if="!session.revoked" :disabled="busy" @click="emit('revoke', session.id)">
        {{ text.revoke }}
      </button>
    </article>
  </section>
</template>
