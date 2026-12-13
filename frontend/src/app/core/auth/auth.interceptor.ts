import { HttpErrorResponse, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';

// these calls open or close the session: they carry no access token and are never retried
const SESSION_CALLS = /^\/api\/auth\/(login|register|refresh|logout)$/;

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (!request.url.startsWith('/api/') || SESSION_CALLS.test(request.url)) {
    return next(request);
  }

  const token = auth.accessToken();
  return next(withToken(request, token)).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status !== 401 || !token) {
        return throwError(() => error);
      }
      return auth.refresh(token).pipe(
        catchError(() => {
          auth.clear();
          void router.navigate(['/connexion'], { queryParams: { retour: router.url } });
          return throwError(() => error);
        }),
        switchMap((fresh) => next(withToken(request, fresh))),
      );
    }),
  );
};

function withToken<T>(request: HttpRequest<T>, token: string | null): HttpRequest<T> {
  return token ? request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : request;
}
