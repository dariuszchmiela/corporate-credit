import { inject } from '@angular/core';
import { CanActivateFn, Router, UrlTree } from '@angular/router';
import { Observable, map, take } from 'rxjs';

import { LOGIN_PATH } from './auth.interceptor';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = (_route, state): Observable<boolean | UrlTree> => {
  const router: Router = inject(Router);
  return inject(AuthService).user$.pipe(
    take(1),
    map((user) => (user ? true : router.createUrlTree([LOGIN_PATH], { queryParams: { returnUrl: state.url } }))),
  );
};
