/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { MemberRequest } from '../models/MemberRequest'
import type { NameRequest } from '../models/NameRequest'
import type { ProjectSummary } from '../models/ProjectSummary'
import type { CancelablePromise } from '../core/CancelablePromise'
import { OpenAPI } from '../core/OpenAPI'
import { request as __request } from '../core/request'
export class ProjectControllerService {
  /**
   * @returns ProjectSummary OK
   * @throws ApiError
   */
  public static listProjects(): CancelablePromise<Array<ProjectSummary>> {
    return __request(OpenAPI, {
      method: 'GET',
      url: '/api/projects',
    })
  }
  /**
   * @param requestBody
   * @returns ProjectSummary OK
   * @throws ApiError
   */
  public static createProject(requestBody: NameRequest): CancelablePromise<ProjectSummary> {
    return __request(OpenAPI, {
      method: 'POST',
      url: '/api/projects',
      body: requestBody,
      mediaType: 'application/json',
    })
  }
  /**
   * @param projectId
   * @param requestBody
   * @returns void
   * @throws ApiError
   */
  public static addMember(projectId: string, requestBody: MemberRequest): CancelablePromise<void> {
    return __request(OpenAPI, {
      method: 'POST',
      url: '/api/projects/{projectId}/members',
      path: {
        projectId: projectId,
      },
      body: requestBody,
      mediaType: 'application/json',
    })
  }
  /**
   * @param projectId
   * @param researcherId
   * @returns void
   * @throws ApiError
   */
  public static removeMember(projectId: string, researcherId: string): CancelablePromise<void> {
    return __request(OpenAPI, {
      method: 'DELETE',
      url: '/api/projects/{projectId}/members/{researcherId}',
      path: {
        projectId: projectId,
        researcherId: researcherId,
      },
    })
  }
}
