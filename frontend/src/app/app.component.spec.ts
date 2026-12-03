import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { RouterTestingModule } from '@angular/router/testing';
import { BehaviorSubject } from 'rxjs';

import { AppComponent } from './app.component';
import { CurrentUser } from './core/auth/auth.models';
import { AuthService } from './core/auth/auth.service';

describe('AppComponent', () => {
  let user$: BehaviorSubject<CurrentUser | null>;
  let logoutSpy: jasmine.Spy;

  beforeEach(async () => {
    user$ = new BehaviorSubject<CurrentUser | null>(null);
    logoutSpy = jasmine.createSpy('logout');
    await TestBed.configureTestingModule({
      imports: [RouterTestingModule],
      declarations: [AppComponent],
      providers: [{ provide: AuthService, useValue: { user$, logout: logoutSpy } }],
    }).compileComponents();
  });

  it('renders the header and a router outlet', () => {
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;

    expect(compiled.querySelector('.app-header')?.textContent).toContain('Corporate Credit');
    expect(compiled.querySelector('router-outlet')).not.toBeNull();
  });

  it('shows no session controls when logged out', () => {
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();

    expect((fixture.nativeElement as HTMLElement).querySelector('.logout')).toBeNull();
  });

  it('shows the login and a logout button when logged in', () => {
    user$.next({ username: 'analyst', roles: ['ANALYST'] });
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    const compiled = fixture.nativeElement as HTMLElement;

    expect(compiled.querySelector('.username')?.textContent).toContain('analyst');
    expect(compiled.querySelector('.logout')).not.toBeNull();
  });

  it('logout clears the session and goes to the login page', () => {
    user$.next({ username: 'analyst', roles: ['ANALYST'] });
    const navigate = spyOn(TestBed.inject(Router), 'navigate');
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();

    (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('.logout')?.click();

    expect(logoutSpy).toHaveBeenCalled();
    expect(navigate).toHaveBeenCalledWith(['/login']);
  });
});
