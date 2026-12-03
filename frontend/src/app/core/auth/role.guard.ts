import { inject } from '@angular/core';
import { CanActivateFn, Router, UrlTree } from '@angular/router';
import { Observable, map, take } from 'rxjs';

import { FlashMessageService } from '../ui/flash-message.service';
import { Role } from './auth.models';
import { AuthService } from './auth.service';

export const FORBIDDEN_MESSAGE = 'You do not have permission to open this page';
export const FORBIDDEN_REDIRECT = '/applications';
export const ROLE_DATA_KEY = 'role';

export const roleGuard: CanActivateFn = (route): Observable<boolean | UrlTree> => {
  const requiredRole: Role = route.data[ROLE_DATA_KEY];
  const router: Router = inject(Router);
  const flash: FlashMessageService = inject(FlashMessageService);
  return inject(AuthService).hasRole$(requiredRole).pipe(
    take(1),
    map((allowed) => {
      if (allowed) {
        return true;
      }
      flash.show(FORBIDDEN_MESSAGE);
      return router.createUrlTree([FORBIDDEN_REDIRECT]);
    }),
  );
};
