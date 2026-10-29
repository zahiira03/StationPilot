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

  return router.createUrlTree([tokenStorage.hasAnyRole('CASHIER') ? '/caisse' : '/dashboard']);
};

export const dashboardGuard: CanActivateFn = () => {
  const tokenStorage = inject(TokenStorageService);
  const router = inject(Router);
  const user = tokenStorage.getCurrentUser();
  const cashierOnly = user?.roles.includes('CASHIER')
    && !user.roles.includes('ADMIN')
    && !user.roles.includes('OPERATOR');

  return cashierOnly ? router.createUrlTree(['/caisse']) : true;
};
