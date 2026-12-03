import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { BehaviorSubject, Observable, map } from 'rxjs';

import { FlashMessageService } from '../ui/flash-message.service';
import { CurrentUser } from './auth.models';
import { AuthService } from './auth.service';
import { roleGuard } from './role.guard';

describe('roleGuard', () => {
  const ANALYST: CurrentUser = { username: 'analyst', roles: ['ANALYST'] };
  const APPROVER: CurrentUser = { username: 'approver', roles: ['APPROVER'] };

  let user$: BehaviorSubject<CurrentUser | null>;
  let router: jasmine.SpyObj<Router>;
  let flash: FlashMessageService;

  const run = (): boolean | UrlTree | undefined => {
    let result: boolean | UrlTree | undefined;
    const route = { data: { role: 'ANALYST' } } as unknown as ActivatedRouteSnapshot;
    const outcome = TestBed.runInInjectionContext(() => roleGuard(route, {} as RouterStateSnapshot)) as Observable<boolean | UrlTree>;
    outcome.subscribe((value) => (result = value));
    return result;
  };

  const currentMessage = (): string | null => {
    let message: string | null = null;
    flash.message$.subscribe((value) => (message = value)).unsubscribe();
    return message;
  };

  beforeEach(() => {
    user$ = new BehaviorSubject<CurrentUser | null>(null);
    router = jasmine.createSpyObj<Router>('Router', ['createUrlTree']);
    router.createUrlTree.and.callFake((commands) => ({ commands }) as unknown as UrlTree);
    TestBed.configureTestingModule({
      providers: [
        { provide: AuthService, useValue: { hasRole$: (role: string) => user$.pipe(map((user) => user?.roles.includes(role as 'ANALYST') ?? false)) } },
        { provide: Router, useValue: router },
      ],
    });
    flash = TestBed.inject(FlashMessageService);
  });

  it('lets a user with the required role in', () => {
    user$.next(ANALYST);

    expect(run()).toBeTrue();
    expect(currentMessage()).toBeNull();
  });

  it('redirects a user without the role to the list and explains why', () => {
    user$.next(APPROVER);

    const result = run();

    expect(router.createUrlTree).toHaveBeenCalledWith(['/applications']);
    expect(result).not.toBeTrue();
    expect(currentMessage()).toBe('You do not have permission to open this page');
  });
});
