/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { Approval } from '../models/Approval'
import type { Pending } from '../models/Pending'
import type { Session } from '../models/Session'
import type { CancelablePromise } from '../core/CancelablePromise'
import { OpenAPI } from '../core/OpenAPI'
import { request as __request } from '../core/request'
export class EnrollmentControllerService {
  /**
   * @param id
   * @returns void
   * @throws ApiError
   */
  public static revokeSession(id: string): CancelablePromise<void> {
    return __request(OpenAPI, {
      method: 'POST',
      url: '/api/sessions/{id}/revoke',
      path: {
        id: id,
      },
    })
  }
  /**
   * @param id
   * @param requestBody
   * @returns void
   * @throws ApiError
   */
  public static approveEnrollment(id: string, requestBody: Approval): CancelablePromise<void> {
    return __request(OpenAPI, {
      method: 'POST',
      url: '/api/enrollments/{id}/approve',
      path: {
        id: id,
      },
      body: requestBody,
      mediaType: 'application/json',
    })
  }
  /**
   * @returns Session OK
   * @throws ApiError
   */
  public static listSessions(): CancelablePromise<Array<Session>> {
    return __request(OpenAPI, {
      method: 'GET',
      url: '/api/sessions',
    })
  }
  /**
   * @returns Pending OK
   * @throws ApiError
   */
  public static listEnrollments(): CancelablePromise<Array<Pending>> {
    return __request(OpenAPI, {
      method: 'GET',
      url: '/api/enrollments',
    })
  }
}
