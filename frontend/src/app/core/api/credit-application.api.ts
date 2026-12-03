import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CreditApplicationListQuery,
  CreditApplicationRequest,
  CreditApplicationResponse,
  DecisionRequest,
  PageResponse,
} from './credit-application.models';

export const CREDIT_APPLICATIONS_URL = '/api/v1/credit-applications';

@Injectable({ providedIn: 'root' })
export class CreditApplicationApi {
  constructor(private readonly http: HttpClient) {}

  list(query: CreditApplicationListQuery): Observable<PageResponse<CreditApplicationResponse>> {
    return this.http.get<PageResponse<CreditApplicationResponse>>(CREDIT_APPLICATIONS_URL, {
      params: this.toParams(query),
    });
  }

  get(id: string): Observable<CreditApplicationResponse> {
    return this.http.get<CreditApplicationResponse>(`${CREDIT_APPLICATIONS_URL}/${id}`);
  }

  create(request: CreditApplicationRequest): Observable<CreditApplicationResponse> {
    return this.http.post<CreditApplicationResponse>(CREDIT_APPLICATIONS_URL, request);
  }

  decide(id: string, request: DecisionRequest): Observable<CreditApplicationResponse> {
    return this.http.post<CreditApplicationResponse>(`${CREDIT_APPLICATIONS_URL}/${id}/decision`, request);
  }

  private toParams(query: CreditApplicationListQuery): HttpParams {
    let params = new HttpParams()
      .set('page', query.page)
      .set('size', query.size)
      .set('sort', `${query.sortField},${query.sortDirection}`);
    if (query.status) {
      params = params.set('status', query.status);
    }
    return params;
  }
}
