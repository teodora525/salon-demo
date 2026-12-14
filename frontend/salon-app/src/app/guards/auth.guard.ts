import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { UserRole } from '../models/auth.model';

export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.isLoggedIn()) {
    return router.createUrlTree(['/login'], { queryParams: { returnUrl: state.url } });
  }
  // Platform SUPER_ADMIN without a bound salon belongs on /super-admin
  if (auth.isSuperAdmin() && !auth.currentUser?.salonId && !state.url.startsWith('/super-admin')) {
    return router.createUrlTree(['/super-admin']);
  }
  return true;
};

export const roleGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.isLoggedIn()) {
    return router.createUrlTree(['/login']);
  }
  const allowedRoles = (route.data?.['roles'] as UserRole[]) || [];
  if (allowedRoles.length === 0 || auth.hasRole(...allowedRoles)) {
    return true;
  }
  return router.createUrlTree(auth.isSuperAdmin() ? ['/super-admin'] : ['/reservations']);
};

export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.isLoggedIn()) {
    return router.createUrlTree(auth.isSuperAdmin() && !auth.currentUser?.salonId ? ['/super-admin'] : ['/reservations']);
  }
  return true;
};
