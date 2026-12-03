import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

import { AuthService } from './auth.service';

export const API_PREFIX = '/api';
export const LOGIN_PATH = '/login';
const AUTHORIZATION_HEADER = 'Authorization';
const HTTP_UNAUTHORIZED = 401;

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth: AuthService = inject(AuthService);
  const router: Router = inject(Router);
  const isApiCall: boolean = request.url.startsWith(API_PREFIX);
  if (!isApiCall || request.headers.has(AUTHORIZATION_HEADER)) {
    return next(request);
  }
  const authorization: string | null = auth.authorization;
  const authorized = authorization ? request.clone({ setHeaders: { [AUTHORIZATION_HEADER]: authorization } }) : request;
  return next(authorized).pipe(
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse && error.status === HTTP_UNAUTHORIZED) {
        auth.logout();
        router.navigate([LOGIN_PATH], { queryParams: { returnUrl: router.url } });
      }
      return throwError(() => error);
    }),
  );
};
