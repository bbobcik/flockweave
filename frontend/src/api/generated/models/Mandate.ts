/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { Summary } from './Summary'
import type { WorkItem } from './WorkItem'
export type Mandate = {
  id?: string
  title?: string
  objective?: string
  lead?: string
  tasks?: Array<WorkItem>
  findings?: Array<Summary>
}
