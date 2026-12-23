/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { Activity } from '../models/Activity'
import type { CancelablePromise } from '../core/CancelablePromise'
import { OpenAPI } from '../core/OpenAPI'
import { request as __request } from '../core/request'
export class ActivityControllerService {
  /**
   * @param projectId
   * @returns Activity OK
   * @throws ApiError
   */
  public static projectActivity(projectId: string): CancelablePromise<Activity> {
    return __request(OpenAPI, {
      method: 'GET',
      url: '/api/projects/{projectId}/activity',
      path: {
        projectId: projectId,
      },
    })
  }
}
