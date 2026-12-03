import { HttpErrorResponse, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

import { AuthService } from './auth.service';

export const API_PREFIX = '/api';
export const LOGIN_PATH = '/login';
const AUTHORIZATION_HEADER = 'Authorization';
const REQUESTED_WITH_HEADER = 'X-Requested-With';
const XML_HTTP_REQUEST = 'XMLHttpRequest';
const HTTP_UNAUTHORIZED = 401;

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith(API_PREFIX)) {
    return next(request);
  }
  const auth: AuthService = inject(AuthService);
  const router: Router = inject(Router);
  const hasOwnCredentials: boolean = request.headers.has(AUTHORIZATION_HEADER);
  return next(withApiHeaders(request, auth.authorization)).pipe(
    catchError((error: unknown) => {
      if (!hasOwnCredentials && isUnauthorized(error)) {
        auth.logout();
        router.navigate([LOGIN_PATH], { queryParams: { returnUrl: router.url } });
      }
      return throwError(() => error);
    }),
  );
};

function withApiHeaders(request: HttpRequest<unknown>, authorization: string | null): HttpRequest<unknown> {
  const headers: Record<string, string> = { [REQUESTED_WITH_HEADER]: XML_HTTP_REQUEST };
  if (authorization && !request.headers.has(AUTHORIZATION_HEADER)) {
    headers[AUTHORIZATION_HEADER] = authorization;
  }
  return request.clone({ setHeaders: headers });
}

function isUnauthorized(error: unknown): boolean {
  return error instanceof HttpErrorResponse && error.status === HTTP_UNAUTHORIZED;
}
