import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthApiService } from '../api/auth-api/auth-api.service';
import { AuthService } from './auth.service';

// Header added to the retry request so the interceptor can detect it and skip
// the refresh logic, preventing an infinite loop if refresh itself returns 401.
const RETRY_HEADER = 'X-Auth-Retry';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authApi     = inject(AuthApiService);
  const authService = inject(AuthService);
  const router      = inject(Router);

  return next(req).pipe(
    catchError((error: unknown) => {
      // Only handle 401s. Pass everything else through.
      if (!(error instanceof HttpErrorResponse) || error.status !== 401) {
        return throwError(() => error);
      }

      // If this request was already the retry (or the refresh call itself),
      // do not attempt another refresh — redirect to login instead.
      if (req.headers.has(RETRY_HEADER)) {
        authService.clearUser();
        void router.navigate(['/login']);
        return throwError(() => error);
      }

      // Attempt token refresh, then replay the original request once.
      return authApi.refresh().pipe(
        switchMap(() => {
          // The BE has issued a new access_token cookie — re-read it so the
          // AuthService signal stays in sync with the new claims.
          authService.syncFromCookie();
          const retryReq = req.clone({
            headers: req.headers.set(RETRY_HEADER, '1'),
          });
          return next(retryReq);
        }),
        catchError((refreshError: unknown) => {
          // Refresh failed — session is gone. Clear state and redirect.
          authService.clearUser();
          void router.navigate(['/login']);
          return throwError(() => refreshError);
        }),
      );
    }),
  );
};
