/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { NameRequest } from '../models/NameRequest'
import type { ResearcherSummary } from '../models/ResearcherSummary'
import type { CancelablePromise } from '../core/CancelablePromise'
import { OpenAPI } from '../core/OpenAPI'
import { request as __request } from '../core/request'
export class ResearcherControllerService {
  /**
   * @returns ResearcherSummary OK
   * @throws ApiError
   */
  public static listResearchers(): CancelablePromise<Array<ResearcherSummary>> {
    return __request(OpenAPI, {
      method: 'GET',
      url: '/api/researchers',
    })
  }
  /**
   * @param requestBody
   * @returns ResearcherSummary OK
   * @throws ApiError
   */
  public static createResearcher(requestBody: NameRequest): CancelablePromise<ResearcherSummary> {
    return __request(OpenAPI, {
      method: 'POST',
      url: '/api/researchers',
      body: requestBody,
      mediaType: 'application/json',
    })
  }
}
