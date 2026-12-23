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
export interface Participant {
  researcherId: string
  name: string
  lastSeenAt?: string
  online: boolean
}
export interface ActivityItem {
  id: string
  senderId: string
  recipientId: string
  kind: 'MESSAGE' | 'REQUEST' | 'RESPONSE'
  urgent: boolean
  createdAt: string
  deliveredAt?: string
  acknowledgedAt?: string
  replyTo?: string
}
export interface Activity {
  participants: Participant[]
  messages: ActivityItem[]
}
export interface Mandate {
  id: string
  title: string
  objective: string
  lead: string
  tasks: WorkItem[]
  findings: Summary[]
}
export interface WorkItem {
  id: string
  title: string
  state: string
  priority: number
  holder: string
  checkpointAt?: string
  escalated: boolean
  history: string[]
}
export interface Summary {
  id: string
  statement: string
  scope: string
  category: string
  number: number
  provenance: string
  decision: string
  objections: number
  evidence: string
}
