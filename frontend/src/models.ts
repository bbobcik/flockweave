export interface Named {
  id: string
  name: string
}
export interface Project extends Named {
  researcherIds: string[]
}
export interface Enrollment {
  id: string
  label: string
  expiresAt: string
}
export interface Session {
  id: string
  label: string
  projectId: string
  researcherId: string
  createdAt: string
  revoked: boolean
}
