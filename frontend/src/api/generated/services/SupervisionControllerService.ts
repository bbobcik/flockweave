/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { Mandate } from '../models/Mandate'
import type { CancelablePromise } from '../core/CancelablePromise'
import { OpenAPI } from '../core/OpenAPI'
import { request as __request } from '../core/request'
export class SupervisionControllerService {
  /**
   * @param projectId
   * @returns Mandate OK
   * @throws ApiError
   */
  public static supervision(projectId: string): CancelablePromise<Array<Mandate>> {
    return __request(OpenAPI, {
      method: 'GET',
      url: '/api/projects/{projectId}/supervision',
      path: {
        projectId: projectId,
      },
    })
  }
}
