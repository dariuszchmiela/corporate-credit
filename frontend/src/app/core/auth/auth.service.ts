import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { BehaviorSubject, Observable, map, tap } from 'rxjs';

import { CurrentUser, Role } from './auth.models';

export const ME_URL = '/api/v1/me';
const BASIC_SCHEME = 'Basic';

interface Session {
  user: CurrentUser;
  authorization: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly session$ = new BehaviorSubject<Session | null>(null);

  readonly user$: Observable<CurrentUser | null> = this.session$.pipe(map((session) => session?.user ?? null));

  constructor(private readonly http: HttpClient) {}

  get authorization(): string | null {
    return this.session$.value?.authorization ?? null;
  }

  login(username: string, password: string): Observable<CurrentUser> {
    const authorization: string = this.basicHeader(username, password);
    return this.http.get<CurrentUser>(ME_URL, { headers: { Authorization: authorization } }).pipe(
      tap((user) => this.session$.next({ user, authorization })),
    );
  }

  logout(): void {
    this.session$.next(null);
  }

  hasRole$(role: Role): Observable<boolean> {
    return this.user$.pipe(map((user) => user?.roles.includes(role) ?? false));
  }

  private basicHeader(username: string, password: string): string {
    const bytes: Uint8Array = new TextEncoder().encode(`${username}:${password}`);
    const binary: string = Array.from(bytes, (byte) => String.fromCharCode(byte)).join('');
    return `${BASIC_SCHEME} ${btoa(binary)}`;
  }
}
