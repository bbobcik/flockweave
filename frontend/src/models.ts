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
