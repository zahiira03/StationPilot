import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { UserRole } from './session-user.model';
import { TokenStorageService } from './token-storage';

export const roleGuard: CanActivateFn = (route) => {
  const tokenStorage = inject(TokenStorageService);
  const router = inject(Router);
  const allowedRoles = (route.data['roles'] ?? []) as UserRole[];

  if (allowedRoles.length === 0 || tokenStorage.hasAnyRole(...allowedRoles)) {
    return true;
  }

  return router.createUrlTree(['/dashboard']);
};
