<script setup lang="ts">
import { onMounted, onUnmounted, ref, watch } from 'vue'
import { projectActivity } from './api'
import SupervisionView from './SupervisionView.vue'
import type { Activity, ActivityItem, Project } from './models'

defineProps<{ projects: Project[] }>()
const selected = ref('')
const data = ref<Activity | null>(null)
const loading = ref(false)
const error = ref('')
const live = ref(false)
let source: EventSource | undefined
let timer: ReturnType<typeof setInterval> | undefined
let sequence = 0
const t = {
  title: 'Communication activity',
  project: 'Project',
  select: 'Select a project',
  refresh: 'Refresh activity',
  loading: 'Loading activity…',
  unavailable: 'Activity unavailable. Refresh to try again.',
  live: 'Live updates on',
  offline: 'Live updates unavailable; refresh for the latest activity.',
  participants: 'Participants',
  messages: 'Messages and requests',
  noParticipants: 'No participants',
  noMessages: 'No activity yet',
  online: 'Online',
  away: 'Offline',
  seen: 'Last seen',
  urgent: 'Urgent',
  request: 'Request',
  response: 'Response',
  message: 'Message',
  reply: 'Response to request',
  pending: 'Pending delivery',
  delivered: 'Delivered',
  acknowledged: 'Acknowledged',
  from: 'From',
  to: 'To',
}
function time(value: string): string {
  return new Date(value).toLocaleString(undefined, {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    timeZoneName: 'short',
  })
}
function person(id: string): string {
  return (
    data.value?.participants.find((item) => item.researcherId === id)?.name ?? 'Unknown participant'
  )
}
function kind(item: ActivityItem): string {
  return item.kind === 'REQUEST' ? t.request : item.kind === 'RESPONSE' ? t.response : t.message
}
function status(item: ActivityItem): string {
  return item.acknowledgedAt ? t.acknowledged : item.deliveredAt ? t.delivered : t.pending
}
async function refresh(): Promise<void> {
  const id = selected.value
  const current = ++sequence
  if (!id) {
    data.value = null
    loading.value = false
    error.value = ''
    return
  }
  loading.value = true
  error.value = ''
  try {
    const result = await projectActivity(id)
    if (current === sequence) data.value = result
  } catch {
    if (current === sequence) {
      data.value = null
      error.value = t.unavailable
    }
  } finally {
    if (current === sequence) loading.value = false
  }
}
watch(selected, refresh)
onMounted(() => {
  timer = setInterval(function () {
    if (selected.value) void refresh()
  }, 30_000)
  if (typeof EventSource === 'undefined') return
  source = new EventSource('/api/activity/events')
  source.onopen = function () {
    live.value = true
    if (selected.value) void refresh()
  }
  source.onerror = function () {
    live.value = false
  }
  source.addEventListener('changed', function (event) {
    if ((event as MessageEvent<string>).data === selected.value) void refresh()
  })
})
onUnmounted(() => {
  sequence++
  source?.close()
  clearInterval(timer)
})
</script>
<template>
  <section class="activity">
    <div class="activity-heading">
      <div>
        <h2>{{ t.title }}</h2>
        <p class="activity-live" aria-live="polite">{{ live ? t.live : t.offline }}</p>
      </div>
      <button :disabled="!selected || loading" @click="refresh">{{ t.refresh }}</button>
    </div>
    <label
      >{{ t.project
      }}<select v-model="selected">
        <option value="">{{ t.select }}</option>
        <option v-for="project in projects" :key="project.id" :value="project.id">
          {{ project.name }}
        </option>
      </select></label
    >
    <p v-if="loading" role="status">{{ t.loading }}</p>
    <p v-if="error" class="error" role="alert">{{ error }}</p>
    <div v-if="data" class="activity-grid">
      <div>
        <h3>{{ t.participants }}</h3>
        <p v-if="!data.participants.length">{{ t.noParticipants }}</p>
        <ul class="people">
          <li v-for="participant in data.participants" :key="participant.researcherId">
            <strong>{{ participant.name }}</strong><span
              class="presence"
              :class="{ online: participant.online }"
              >{{ participant.online ? t.online : t.away }}</span
            ><small v-if="participant.lastSeenAt"
              >{{ t.seen }}: {{ time(participant.lastSeenAt) }}</small
            >
          </li>
        </ul>
      </div>
      <div>
        <h3>{{ t.messages }}</h3>
        <p v-if="!data.messages.length">{{ t.noMessages }}</p>
        <ol class="activity-list">
          <li v-for="item in data.messages" :id="`activity-${item.id}`" :key="item.id">
            <div class="activity-row">
              <strong>{{ kind(item) }}</strong><span v-if="item.urgent" class="urgent">{{
                t.urgent
              }}</span
              ><span class="status">{{ status(item) }}</span>
            </div>
            <p>
              {{ t.from }} {{ person(item.senderId) }} · {{ t.to }} {{ person(item.recipientId) }}
            </p>
            <p>
              <time :datetime="item.createdAt">{{ time(item.createdAt) }}</time>
            </p>
            <a v-if="item.replyTo" :href="`#activity-${item.replyTo}`">{{ t.reply }}</a>
          </li>
        </ol>
      </div>
    </div>
    <SupervisionView v-if="selected" :project-id="selected" />
  </section>
</template>
<style scoped>
.activity {
  grid-column: 1 / -1;
}
.activity-heading,
.activity-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 0.75rem;
  flex-wrap: wrap;
}
.activity-heading h2 {
  margin-bottom: 0.2rem;
}
.activity-live {
  color: var(--muted);
  font-size: 0.85rem;
  margin: 0;
}
.activity-grid {
  display: grid;
  grid-template-columns: minmax(12rem, 1fr) minmax(18rem, 2fr);
  gap: 2rem;
  margin-top: 1rem;
}
.people,
.activity-list {
  list-style: none;
  padding: 0;
  margin: 0;
}
.people li,
.activity-list li {
  border-top: 1px solid var(--border);
  padding: 0.8rem 0;
}
.people li {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 0.25rem;
}
.people small {
  grid-column: 1 / -1;
  color: var(--muted);
}
.activity-list p {
  margin: 0.25rem 0;
  color: var(--muted);
}
.presence,
.status,
.urgent {
  border: 1px solid var(--border);
  border-radius: 2rem;
  padding: 0.15rem 0.55rem;
  font-size: 0.8rem;
}
.presence.online {
  color: var(--accent);
  border-color: var(--accent);
}
.urgent {
  color: var(--error);
  border-color: var(--error);
}
@media (max-width: 700px) {
  .activity-grid {
    grid-template-columns: 1fr;
    gap: 1rem;
  }
}
</style>
