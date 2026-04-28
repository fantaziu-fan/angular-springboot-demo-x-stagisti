import { inject } from '@angular/core';
import { ActivatedRouteSnapshot, CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

// Functional guard — reads minRole from route data to enforce role-based access.
// Usage in routes: canActivate: [authGuard], data: { minRole: 'viewer' }
export const authGuard: CanActivateFn = (route: ActivatedRouteSnapshot) => {
  const authService = inject(AuthService);
  const router      = inject(Router);

  if (!authService.isAuthenticated()) {
    return router.createUrlTree(['/login']);
  }

  const minRole = route.data['minRole'] as string | undefined;
  if (minRole && !authService.hasRole(minRole)) {
    // Authenticated but insufficient role — redirect to root.
    return router.createUrlTree(['/']);
  }

  return true;
};
