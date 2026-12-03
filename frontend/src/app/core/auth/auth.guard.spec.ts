import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { BehaviorSubject, Observable } from 'rxjs';

import { CurrentUser } from './auth.models';
import { authGuard } from './auth.guard';
import { AuthService } from './auth.service';

describe('authGuard', () => {
  const REQUESTED_URL = '/applications/new';
  const USER: CurrentUser = { username: 'analyst', roles: ['ANALYST'] };

  let user$: BehaviorSubject<CurrentUser | null>;
  let router: jasmine.SpyObj<Router>;

  const run = (): boolean | UrlTree | undefined => {
    let result: boolean | UrlTree | undefined;
    const state = { url: REQUESTED_URL } as RouterStateSnapshot;
    const outcome = TestBed.runInInjectionContext(() => authGuard({} as ActivatedRouteSnapshot, state)) as Observable<boolean | UrlTree>;
    outcome.subscribe((value) => (result = value));
    return result;
  };

  beforeEach(() => {
    user$ = new BehaviorSubject<CurrentUser | null>(null);
    router = jasmine.createSpyObj<Router>('Router', ['createUrlTree']);
    router.createUrlTree.and.callFake((commands, extras) => ({ commands, extras }) as unknown as UrlTree);
    TestBed.configureTestingModule({
      providers: [
        { provide: AuthService, useValue: { user$ } },
        { provide: Router, useValue: router },
      ],
    });
  });

  it('lets a logged in user through', () => {
    user$.next(USER);

    expect(run()).toBeTrue();
  });

  it('redirects to the login page with the return URL when logged out', () => {
    const result = run();

    expect(router.createUrlTree).toHaveBeenCalledWith(['/login'], { queryParams: { returnUrl: REQUESTED_URL } });
    expect(result).not.toBeTrue();
  });
});
