import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { CREDIT_APPLICATIONS_URL, CreditApplicationApi } from './credit-application.api';
import { CreditApplicationResponse, PageResponse } from './credit-application.models';

describe('CreditApplicationApi', () => {
  const emptyPage: PageResponse<CreditApplicationResponse> = {
    content: [],
    page: 0,
    size: 20,
    totalElements: 0,
    totalPages: 0,
  };

  let api: CreditApplicationApi;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [HttpClientTestingModule] });
    api = TestBed.inject(CreditApplicationApi);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('sends status, page, size and sort as query parameters', () => {
    api.list({ status: 'SUBMITTED', page: 1, size: 10, sortField: 'amount', sortDirection: 'asc' }).subscribe();

    const request = http.expectOne((candidate) => candidate.url === CREDIT_APPLICATIONS_URL);
    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('status')).toBe('SUBMITTED');
    expect(request.request.params.get('page')).toBe('1');
    expect(request.request.params.get('size')).toBe('10');
    expect(request.request.params.get('sort')).toBe('amount,asc');
    request.flush(emptyPage);
  });

  it('omits the status parameter when no status is selected', () => {
    api.list({ page: 0, size: 20, sortField: 'createdAt', sortDirection: 'desc' }).subscribe();

    const request = http.expectOne((candidate) => candidate.url === CREDIT_APPLICATIONS_URL);
    expect(request.request.params.has('status')).toBeFalse();
    expect(request.request.params.get('sort')).toBe('createdAt,desc');
    request.flush(emptyPage);
  });

  it('returns the page from the response body', () => {
    let result: PageResponse<CreditApplicationResponse> | undefined;
    api.list({ page: 0, size: 20, sortField: 'createdAt', sortDirection: 'desc' }).subscribe((page) => (result = page));

    http.expectOne((candidate) => candidate.url === CREDIT_APPLICATIONS_URL).flush({ ...emptyPage, totalElements: 7 });

    expect(result?.totalElements).toBe(7);
  });
});
