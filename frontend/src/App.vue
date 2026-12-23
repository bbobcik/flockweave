<script setup lang="ts">
import { onMounted, ref } from 'vue'
import EnrollmentView from './EnrollmentView.vue'
import ActivityView from './ActivityView.vue'
import * as api from './api'
import type { Enrollment, Named, Project, Session } from './models'

const authenticated = ref(false),
  loading = ref(true),
  loaded = ref(false),
  busy = ref(false),
  error = ref('')
const username = ref(''),
  password = ref(''),
  projectName = ref(''),
  researcherName = ref(''),
  projectId = ref(''),
  researcherId = ref('')
const projects = ref<Project[]>([]),
  researchers = ref<Named[]>([]),
  enrollments = ref<Enrollment[]>([]),
  sessions = ref<Session[]>([])
const t = {
  title: 'Flockweave',
  signIn: 'Sign in',
  signOut: 'Sign out',
  username: 'Username',
  password: 'Password',
  projects: 'Projects',
  researchers: 'Researchers',
  name: 'Name',
  createProject: 'Create project',
  createResearcher: 'Create researcher',
  members: 'Project membership',
  console: 'Research access',
  noMembers: 'No members',
  project: 'Project',
  researcher: 'Researcher',
  addMember: 'Add member',
  choose: 'Select',
  refresh: 'Refresh',
  loading: 'Loading…',
  empty: 'None',
  retry: 'Try again',
}
async function refresh(): Promise<void> {
  const [p, r, e, s] = await Promise.all([
    api.listProjects(),
    api.listResearchers(),
    api.listEnrollments(),
    api.listSessions(),
  ])
  projects.value = p
  researchers.value = r
  enrollments.value = e
  sessions.value = s
  loaded.value = true
}
async function run(action: () => Promise<void>): Promise<void> {
  busy.value = true
  error.value = ''
  try {
    await action()
  } catch (e) {
    error.value = e instanceof Error ? e.message : 'The operation failed. Try again.'
  } finally {
    busy.value = false
    loading.value = false
  }
}
async function initialize(): Promise<void> {
  await run(async function () {
    authenticated.value = await api.operator()
    if (authenticated.value) await refresh()
  })
}
async function signIn(): Promise<void> {
  await run(async function () {
    await api.login(username.value, password.value)
    password.value = ''
    authenticated.value = true
    await refresh()
  })
}
async function signOut(): Promise<void> {
  await run(async function () {
    await api.logout()
    authenticated.value = false
    loaded.value = false
  })
}
async function createProject(): Promise<void> {
  await run(async function () {
    await api.createProject(projectName.value)
    projectName.value = ''
    await refresh()
  })
}
async function createResearcher(): Promise<void> {
  await run(async function () {
    await api.createResearcher(researcherName.value)
    researcherName.value = ''
    await refresh()
  })
}
async function addMember(): Promise<void> {
  await run(async function () {
    await api.addMember(projectId.value, researcherId.value)
    await refresh()
  })
}
async function approve(id: string, researcher: string, project: string): Promise<void> {
  await run(async function () {
    try {
      await api.approve(id, researcher, project)
    } finally {
      await refresh()
    }
  })
}
async function revoke(id: string): Promise<void> {
  await run(async function () {
    await api.revoke(id)
    await refresh()
  })
}
onMounted(initialize)
</script>
<template>
  <header>
    <h1>
      <svg
        aria-hidden="true"
        viewBox="0 0 36 32"
        width="36"
        height="32"
        fill="none"
        stroke="currentColor"
        stroke-width="3"
        stroke-linecap="round"
      >
        <path d="M2 7q9 0 16 16Q25 7 34 7" />
        <path d="M2 16q6 0 11 10m10 0q5-10 11-10M11 3l7 8 7-8" stroke="#90e4cf" /></svg
      >{{ t.title }}
    </h1>
    <button v-if="authenticated" :disabled="busy" @click="signOut">{{ t.signOut }}</button>
  </header>
  <main :class="{ dashboard: authenticated }">
    <p v-if="loading">{{ t.loading }}</p>
    <p v-if="error" class="error" role="alert">
      {{ error }} <button v-if="!authenticated" @click="initialize">{{ t.retry }}</button>
    </p>
    <section v-if="!loading && !authenticated">
      <h2>{{ t.signIn }}</h2>
      <form @submit.prevent="signIn">
        <label>{{ t.username }}<input v-model="username" autocomplete="username" required /></label
        ><label
          >{{ t.password
          }}<input
            v-model="password"
            type="password"
            autocomplete="current-password"
            required /></label
        ><button :disabled="busy">{{ t.signIn }}</button>
      </form>
    </section>
    <template v-if="authenticated">
      <div class="toolbar">
        <strong>{{ t.console }}</strong>
        <button :disabled="busy" @click="run(refresh)">{{ t.refresh }}</button>
      </div>
      <section v-if="loaded" class="directory">
        <h2>{{ t.projects }}</h2>
        <ul>
          <li v-for="project in projects" :key="project.id">
            {{ project.name }}
            <small>{{
              researchers
                .filter((person) => project.researcherIds.includes(person.id))
                .map((person) => person.name)
                .join(', ') || t.noMembers
            }}</small>
          </li>
        </ul>
        <p v-if="!projects.length">{{ t.empty }}</p>
        <form @submit.prevent="createProject">
          <label>{{ t.name }}<input v-model="projectName" required /></label
          ><button :disabled="busy">{{ t.createProject }}</button>
        </form>
      </section>
      <section v-if="loaded" class="directory">
        <h2>{{ t.researchers }}</h2>
        <ul>
          <li v-for="researcher in researchers" :key="researcher.id">{{ researcher.name }}</li>
        </ul>
        <p v-if="!researchers.length">{{ t.empty }}</p>
        <form @submit.prevent="createResearcher">
          <label>{{ t.name }}<input v-model="researcherName" required /></label
          ><button :disabled="busy">{{ t.createResearcher }}</button>
        </form>
      </section>
      <section v-if="loaded">
        <h2>{{ t.members }}</h2>
        <form @submit.prevent="addMember">
          <label
            >{{ t.project
            }}<select v-model="projectId" required>
              <option value="">{{ t.choose }}</option>
              <option v-for="project in projects" :key="project.id" :value="project.id">
                {{ project.name }}
              </option>
            </select></label
          ><label
            >{{ t.researcher
            }}<select v-model="researcherId" required>
              <option value="">{{ t.choose }}</option>
              <option v-for="researcher in researchers" :key="researcher.id" :value="researcher.id">
                {{ researcher.name }}
              </option>
            </select></label
          ><button :disabled="busy">{{ t.addMember }}</button>
        </form>
      </section>
      <ActivityView v-if="loaded" :projects="projects" />
      <EnrollmentView
        v-if="loaded"
        :enrollments="enrollments"
        :sessions="sessions"
        :projects="projects"
        :researchers="researchers"
        :busy="busy"
        @approve="approve"
        @revoke="revoke"
      />
    </template>
  </main>
</template>
