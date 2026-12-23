/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { OperatorStatus } from '../models/OperatorStatus'
import type { PasswordRequest } from '../models/PasswordRequest'
import type { CancelablePromise } from '../core/CancelablePromise'
import { OpenAPI } from '../core/OpenAPI'
import { request as __request } from '../core/request'
export class OperatorControllerService {
  /**
   * @param requestBody
   * @returns void
   * @throws ApiError
   */
  public static changePassword(requestBody: PasswordRequest): CancelablePromise<void> {
    return __request(OpenAPI, {
      method: 'POST',
      url: '/api/operator/password',
      body: requestBody,
      mediaType: 'application/json',
    })
  }
  /**
   * @returns OperatorStatus OK
   * @throws ApiError
   */
  public static operator(): CancelablePromise<OperatorStatus> {
    return __request(OpenAPI, {
      method: 'GET',
      url: '/api/operator',
    })
  }
}
