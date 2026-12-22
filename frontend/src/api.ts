import {
  EnrollmentControllerService,
  OpenAPI,
  OperatorControllerService,
  ProjectControllerService,
  ResearcherControllerService,
} from './api/generated'
import type { Enrollment, Named, Project, Session } from './models'

let token = ''
OpenAPI.BASE = ''
OpenAPI.WITH_CREDENTIALS = true
OpenAPI.CREDENTIALS = 'same-origin'
OpenAPI.HEADERS = async function () {
  return { 'X-CSRF-TOKEN': token }
}
function invalid(): never {
  throw new Error('The server returned an invalid response. Refresh and try again.')
}
function named(value: { id?: string; name?: string }): Named {
  if (typeof value.id !== 'string' || typeof value.name !== 'string') return invalid()
  return { id: value.id, name: value.name }
}
function project(value: { id?: string; name?: string; researcherIds?: string[] }): Project {
  if (
    !Array.isArray(value.researcherIds) ||
    !value.researcherIds.every((id) => typeof id === 'string')
  )
    return invalid()
  return { ...named(value), researcherIds: value.researcherIds }
}
function enrollment(value: { id?: string; label?: string; expiresAt?: string }): Enrollment {
  if (
    typeof value.id !== 'string' ||
    typeof value.label !== 'string' ||
    typeof value.expiresAt !== 'string'
  )
    return invalid()
  return { id: value.id, label: value.label, expiresAt: value.expiresAt }
}
function session(value: {
  id?: string
  label?: string
  projectId?: string
  researcherId?: string
  createdAt?: string
  revoked?: boolean
}): Session {
  if (
    typeof value.id !== 'string' ||
    typeof value.label !== 'string' ||
    typeof value.projectId !== 'string' ||
    typeof value.researcherId !== 'string' ||
    typeof value.createdAt !== 'string' ||
    typeof value.revoked !== 'boolean'
  )
    return invalid()
  return {
    id: value.id,
    label: value.label,
    projectId: value.projectId,
    researcherId: value.researcherId,
    createdAt: value.createdAt,
    revoked: value.revoked,
  }
}
async function call<T>(action: () => PromiseLike<T>): Promise<T> {
  try {
    return await action()
  } catch {
    throw new Error('The request failed. Refresh and try again.')
  }
}
export async function operator(): Promise<boolean> {
  const state = await call(() => OperatorControllerService.operator())
  if (typeof state.authenticated !== 'boolean' || typeof state.csrfToken !== 'string')
    return invalid()
  token = state.csrfToken
  return state.authenticated
}
export async function login(username: string, password: string): Promise<void> {
  const response = await fetch('/login', {
    method: 'POST',
    credentials: 'same-origin',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded', 'X-CSRF-TOKEN': token },
    body: new URLSearchParams({ username, password }),
  })
  if (!response.ok) throw new Error('Sign in failed. Check your credentials and try again.')
  await operator()
}
export async function logout(): Promise<void> {
  const response = await fetch('/logout', {
    method: 'POST',
    credentials: 'same-origin',
    headers: { 'X-CSRF-TOKEN': token },
  })
  if (!response.ok) throw new Error('Sign out failed. Try again.')
  await operator()
}
export async function listProjects(): Promise<Project[]> {
  return (await call(() => ProjectControllerService.listProjects())).map(project)
}
export async function listResearchers(): Promise<Named[]> {
  return (await call(() => ResearcherControllerService.listResearchers())).map(named)
}
export async function listEnrollments(): Promise<Enrollment[]> {
  return (await call(() => EnrollmentControllerService.listEnrollments())).map(enrollment)
}
export async function listSessions(): Promise<Session[]> {
  return (await call(() => EnrollmentControllerService.listSessions())).map(session)
}
export async function createProject(name: string): Promise<Project> {
  return project(await call(() => ProjectControllerService.createProject({ name })))
}
export async function createResearcher(name: string): Promise<Named> {
  return named(await call(() => ResearcherControllerService.createResearcher({ name })))
}
export async function addMember(projectId: string, researcherId: string): Promise<void> {
  await call(() => ProjectControllerService.addMember(projectId, { researcherId }))
}
export async function approve(id: string, researcherId: string, projectId: string): Promise<void> {
  await call(() => EnrollmentControllerService.approveEnrollment(id, { researcherId, projectId }))
}
export async function revoke(id: string): Promise<void> {
  await call(() => EnrollmentControllerService.revokeSession(id))
}
