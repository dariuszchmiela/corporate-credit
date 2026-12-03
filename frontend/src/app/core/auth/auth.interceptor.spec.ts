import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';

import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';

describe('authInterceptor', () => {
  const API_URL = '/api/v1/credit-applications';
  const AUTHORIZATION = 'Basic YW5hbHlzdDphbmFseXN0MTIz';
  const CURRENT_URL = '/applications/42';

  let client: HttpClient;
  let http: HttpTestingController;
  let auth: { authorization: string | null; logout: jasmine.Spy };
  let router: { url: string; navigate: jasmine.Spy };

  beforeEach(() => {
    auth = { authorization: AUTHORIZATION, logout: jasmine.createSpy('logout') };
    router = { url: CURRENT_URL, navigate: jasmine.createSpy('navigate') };
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: auth },
        { provide: Router, useValue: router },
      ],
    });
    client = TestBed.inject(HttpClient);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('adds the Authorization header to API calls', () => {
    client.get(API_URL).subscribe();

    const request = http.expectOne(API_URL);
    expect(request.request.headers.get('Authorization')).toBe(AUTHORIZATION);
    request.flush({});
  });

  it('marks API calls as XMLHttpRequest, also the login call with its own credentials', () => {
    client.get(API_URL, { headers: { Authorization: 'Basic other' } }).subscribe();

    const request = http.expectOne(API_URL);
    expect(request.request.headers.get('X-Requested-With')).toBe('XMLHttpRequest');
    request.flush({});
  });

  it('does not add the header when logged out', () => {
    auth.authorization = null;

    client.get(API_URL).subscribe();

    const request = http.expectOne(API_URL);
    expect(request.request.headers.has('Authorization')).toBeFalse();
    expect(request.request.headers.get('X-Requested-With')).toBe('XMLHttpRequest');
    request.flush({});
  });

  it('does not add the header to other URLs', () => {
    client.get('/assets/config.json').subscribe();

    const request = http.expectOne('/assets/config.json');
    expect(request.request.headers.has('Authorization')).toBeFalse();
    expect(request.request.headers.has('X-Requested-With')).toBeFalse();
    request.flush({});
  });

  it('logs out and redirects to the login page with the return URL on 401', () => {
    let failed = false;
    client.get(API_URL).subscribe({ error: () => (failed = true) });

    http.expectOne(API_URL).flush({ status: 401 }, { status: 401, statusText: 'Unauthorized' });

    expect(failed).toBeTrue();
    expect(auth.logout).toHaveBeenCalled();
    expect(router.navigate).toHaveBeenCalledWith(['/login'], { queryParams: { returnUrl: CURRENT_URL } });
  });

  it('does not log out on other errors', () => {
    client.get(API_URL).subscribe({ error: () => undefined });

    http.expectOne(API_URL).flush({ status: 403 }, { status: 403, statusText: 'Forbidden' });

    expect(auth.logout).not.toHaveBeenCalled();
    expect(router.navigate).not.toHaveBeenCalled();
  });

  it('leaves a request with its own Authorization header alone, even on 401', () => {
    client.get(API_URL, { headers: { Authorization: 'Basic other' } }).subscribe({ error: () => undefined });

    const request = http.expectOne(API_URL);
    expect(request.request.headers.get('Authorization')).toBe('Basic other');
    request.flush({}, { status: 401, statusText: 'Unauthorized' });

    expect(auth.logout).not.toHaveBeenCalled();
    expect(router.navigate).not.toHaveBeenCalled();
  });
});
