import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import {
  CreditApplicationListQuery,
  CreditApplicationResponse,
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
