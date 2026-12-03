import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { CurrentUser } from './auth.models';
import { AuthService, ME_URL } from './auth.service';

describe('AuthService', () => {
  const USERNAME = 'analyst';
  const PASSWORD = 'analyst123';
  const EXPECTED_HEADER = `Basic ${btoa(`${USERNAME}:${PASSWORD}`)}`;
  const USER: CurrentUser = { username: USERNAME, roles: ['ANALYST'] };

  let service: AuthService;
  let http: HttpTestingController;

  const currentUser = (): CurrentUser | null | undefined => {
    let value: CurrentUser | null | undefined;
    service.user$.subscribe((user) => (value = user)).unsubscribe();
    return value;
  };

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [HttpClientTestingModule] });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('starts logged out', () => {
    expect(currentUser()).toBeNull();
    expect(service.authorization).toBeNull();
  });

  it('calls /me with a Basic header and keeps the user', () => {
    service.login(USERNAME, PASSWORD).subscribe();

    const request = http.expectOne(ME_URL);
    expect(request.request.method).toBe('GET');
    expect(request.request.headers.get('Authorization')).toBe(EXPECTED_HEADER);
    request.flush(USER);

    expect(currentUser()).toEqual(USER);
    expect(service.authorization).toBe(EXPECTED_HEADER);
  });

  it('keeps nothing in browser storage', () => {
    localStorage.clear();
    sessionStorage.clear();

    service.login(USERNAME, PASSWORD).subscribe();
    http.expectOne(ME_URL).flush(USER);

    expect(localStorage.length).toBe(0);
    expect(sessionStorage.length).toBe(0);
  });

  it('stays logged out and reports the error when the login fails', () => {
    let failed = false;
    service.login(USERNAME, 'wrong').subscribe({ error: () => (failed = true) });

    http.expectOne(ME_URL).flush({ status: 401 }, { status: 401, statusText: 'Unauthorized' });

    expect(failed).toBeTrue();
    expect(currentUser()).toBeNull();
    expect(service.authorization).toBeNull();
  });

  it('logout clears the user and the credentials', () => {
    service.login(USERNAME, PASSWORD).subscribe();
    http.expectOne(ME_URL).flush(USER);

    service.logout();

    expect(currentUser()).toBeNull();
    expect(service.authorization).toBeNull();
  });

  it('tells whether the user has a role', () => {
    service.login(USERNAME, PASSWORD).subscribe();
    http.expectOne(ME_URL).flush(USER);
    const results: boolean[] = [];

    service.hasRole$('ANALYST').subscribe((value) => results.push(value)).unsubscribe();
    service.hasRole$('APPROVER').subscribe((value) => results.push(value)).unsubscribe();

    expect(results).toEqual([true, false]);
  });

  it('encodes non-ASCII credentials as UTF-8', () => {
    service.login('zażółć', 'gęślą').subscribe();

    const header = http.expectOne(ME_URL).request.headers.get('Authorization') as string;
    const decoded = new TextDecoder().decode(Uint8Array.from(atob(header.replace('Basic ', '')), (char) => char.charCodeAt(0)));
    expect(decoded).toBe('zażółć:gęślą');
  });
});
