import {
  ActivityControllerService,
  EnrollmentControllerService,
  OpenAPI,
  OperatorControllerService,
  ProjectControllerService,
  ResearcherControllerService,
  SupervisionControllerService,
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
export type Access = 'guest' | 'setup' | 'admin'
export async function operator(): Promise<Access> {
  const state = await call(() => OperatorControllerService.operator())
  if (typeof state.authenticated !== 'boolean' || typeof state.csrfToken !== 'string')
    return invalid()
  token = state.csrfToken
  if (!state.authenticated) return 'guest'
  if (typeof state.passwordChangeRequired !== 'boolean') return invalid()
  return state.passwordChangeRequired ? 'setup' : 'admin'
}
export async function login(username: string, password: string): Promise<Access> {
  const response = await fetch('/login', {
    method: 'POST',
    credentials: 'same-origin',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded', 'X-CSRF-TOKEN': token },
    body: new URLSearchParams({ username, password }),
  })
  if (!response.ok) throw new Error('Sign in failed. Check your credentials and try again.')
  return operator()
}
export async function changePassword(password: string): Promise<void> {
  try {
    await OperatorControllerService.changePassword({ password })
  } catch {
    throw new Error('Cannot change password. Choose a different password or sign in again.')
  }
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

function stringValue(value: unknown): string {
  return typeof value === 'string' ? value : invalid()
}
function integerValue(value: unknown): number {
  return typeof value === 'number' && Number.isInteger(value) ? value : invalid()
}
export async function supervision(projectId: string): Promise<import('./models').Mandate[]> {
  const result = await call(() => SupervisionControllerService.supervision(projectId))
  if (!Array.isArray(result)) return invalid()
  return result.map((item) => {
    if (!Array.isArray(item.tasks) || !Array.isArray(item.findings)) return invalid()
    return {
      id: stringValue(item.id),
      title: stringValue(item.title),
      objective: stringValue(item.objective),
      lead: stringValue(item.lead),
      tasks: item.tasks.map((task) => {
        if (typeof task.escalated !== 'boolean' || !Array.isArray(task.history)) return invalid()
        return {
          id: stringValue(task.id),
          title: stringValue(task.title),
          state: stringValue(task.state),
          priority: integerValue(task.priority),
          holder: stringValue(task.holder),
          escalated: task.escalated,
          history: task.history.map(stringValue),
          ...(task.checkpointAt == null ? {} : { checkpointAt: stringValue(task.checkpointAt) }),
        }
      }),
      findings: item.findings.map((finding) => ({
        id: stringValue(finding.id),
        statement: stringValue(finding.statement),
        scope: stringValue(finding.scope),
        category: stringValue(finding.category),
        number: integerValue(finding.number),
        provenance: stringValue(finding.provenance),
        decision: stringValue(finding.decision),
        objections: integerValue(finding.objections),
        evidence: stringValue(finding.evidence),
      })),
    }
  })
}
export async function projectActivity(projectId: string): Promise<import('./models').Activity> {
  const result = await call(() => ActivityControllerService.projectActivity(projectId))
  if (!Array.isArray(result.participants) || !Array.isArray(result.messages)) return invalid()
  const participants = result.participants.map((value) => {
    if (
      typeof value.researcherId !== 'string' ||
      typeof value.name !== 'string' ||
      typeof value.online !== 'boolean'
    )
      return invalid()
    if (
      value.lastSeenAt != null &&
      (typeof value.lastSeenAt !== 'string' || !Number.isFinite(Date.parse(value.lastSeenAt)))
    )
      return invalid()
    return {
      researcherId: value.researcherId,
      name: value.name,
      online: value.online,
      ...(value.lastSeenAt == null ? {} : { lastSeenAt: value.lastSeenAt }),
    }
  })
  const messages = result.messages.map((value): import('./models').ActivityItem => {
    if (
      typeof value.id !== 'string' ||
      typeof value.senderId !== 'string' ||
      typeof value.recipientId !== 'string' ||
      (value.kind !== 'MESSAGE' && value.kind !== 'REQUEST' && value.kind !== 'RESPONSE') ||
      typeof value.urgent !== 'boolean' ||
      typeof value.createdAt !== 'string' ||
      !Number.isFinite(Date.parse(value.createdAt))
    )
      return invalid()
    if (
      value.deliveredAt != null &&
      (typeof value.deliveredAt !== 'string' || !Number.isFinite(Date.parse(value.deliveredAt)))
    )
      return invalid()
    if (
      value.acknowledgedAt != null &&
      (typeof value.acknowledgedAt !== 'string' ||
        !Number.isFinite(Date.parse(value.acknowledgedAt)))
    )
      return invalid()
    if (value.replyTo != null && typeof value.replyTo !== 'string') return invalid()
    return {
      id: value.id,
      senderId: value.senderId,
      recipientId: value.recipientId,
      kind: value.kind,
      urgent: value.urgent,
      createdAt: value.createdAt,
      ...(value.deliveredAt == null ? {} : { deliveredAt: value.deliveredAt }),
      ...(value.acknowledgedAt == null ? {} : { acknowledgedAt: value.acknowledgedAt }),
      ...(value.replyTo == null ? {} : { replyTo: value.replyTo }),
    }
  })
  return { participants, messages }
}
