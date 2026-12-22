/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { OperatorStatus } from '../models/OperatorStatus'
import type { CancelablePromise } from '../core/CancelablePromise'
import { OpenAPI } from '../core/OpenAPI'
import { request as __request } from '../core/request'
export class OperatorControllerService {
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
