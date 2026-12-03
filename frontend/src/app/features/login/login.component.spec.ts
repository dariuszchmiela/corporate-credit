import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Subject, of, throwError } from 'rxjs';

import { CurrentUser } from '../../core/auth/auth.models';
import { AuthService } from '../../core/auth/auth.service';
import { LoginComponent } from './login.component';

describe('LoginComponent', () => {
  const USER: CurrentUser = { username: 'analyst', roles: ['ANALYST'] };

  let loginSpy: jasmine.Spy;
  let element: HTMLElement;
  let harness: RouterTestingHarness;
  let router: Router;

  async function open(url = '/login'): Promise<void> {
    harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(url, LoginComponent);
    element = harness.routeNativeElement as HTMLElement;
    harness.detectChanges();
    router = TestBed.inject(Router);
  }

  function fill(id: string, value: string): void {
    const input = element.querySelector<HTMLInputElement>(`#${id}`) as HTMLInputElement;
    input.value = value;
    input.dispatchEvent(new Event('input'));
  }

  function submit(): void {
    element.querySelector<HTMLFormElement>('form')?.dispatchEvent(new Event('submit'));
    harness.detectChanges();
  }

  async function settle(): Promise<void> {
    await new Promise<void>((resolve) => setTimeout(resolve));
  }

  beforeEach(() => {
    loginSpy = jasmine.createSpy('login').and.returnValue(of(USER));
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: 'login', component: LoginComponent },
          { path: 'applications', component: LoginComponent },
          { path: 'applications/new', component: LoginComponent },
        ]),
        { provide: AuthService, useValue: { login: loginSpy } },
      ],
    });
  });

  it('logs in and goes to the list by default', async () => {
    await open();
    fill('username', 'analyst');
    fill('password', 'analyst123');

    submit();
    await settle();

    expect(loginSpy).toHaveBeenCalledWith('analyst', 'analyst123');
    expect(router.url).toBe('/applications');
  });

  it('goes back to the requested page after logging in', async () => {
    await open('/login?returnUrl=%2Fapplications%2Fnew');
    fill('username', 'analyst');
    fill('password', 'analyst123');

    submit();
    await settle();

    expect(router.url).toBe('/applications/new');
  });

  it('ignores a return URL that leaves the application', async () => {
    await open('/login?returnUrl=%2F%2Fevil.example.com');
    fill('username', 'analyst');
    fill('password', 'analyst123');

    submit();
    await settle();

    expect(router.url).toBe('/applications');
  });

  it('shows a message for invalid credentials and allows another attempt', async () => {
    loginSpy.and.returnValue(throwError(() => new HttpErrorResponse({ status: 401 })));
    await open();
    fill('username', 'analyst');
    fill('password', 'wrong');

    submit();

    expect(element.querySelector('.error')?.textContent).toContain('Invalid login or password');
    expect(element.querySelector<HTMLButtonElement>('.submit')?.disabled).toBeFalse();
    expect(router.url).toBe('/login');
  });

  it('shows the server problem for other failures', async () => {
    loginSpy.and.returnValue(throwError(() => new HttpErrorResponse({ status: 503, error: { status: 503, detail: 'Service down' } })));
    await open();
    fill('username', 'analyst');
    fill('password', 'analyst123');

    submit();

    expect(element.querySelector('.error')?.textContent).toContain('Service down');
  });

  it('does not call the API when the form is empty', async () => {
    await open();

    submit();

    expect(loginSpy).not.toHaveBeenCalled();
  });

  it('blocks the button while logging in', async () => {
    loginSpy.and.returnValue(new Subject<CurrentUser>());
    await open();
    fill('username', 'analyst');
    fill('password', 'analyst123');

    submit();
    submit();

    expect(element.querySelector<HTMLButtonElement>('.submit')?.disabled).toBeTrue();
    expect(loginSpy).toHaveBeenCalledTimes(1);
  });
});
