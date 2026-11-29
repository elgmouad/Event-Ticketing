import { HttpErrorResponse, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, switchMap, throwError } from 'rxjs';
import { Session } from './session';

/** These endpoints work without an access token. */
const WITHOUT_TOKEN = /^\/api\/v1\/auth\/(register|login|refresh|logout)$/;

/** Adds the access token to API calls and renews it once when the API reports that it is not valid. */
export const authInterceptor: HttpInterceptorFn = (request, next) => {
  const session = inject(Session);
  const token = session.accessToken();
  // Only relative API addresses receive the token, never another server.
  if (!token || !request.url.startsWith('/api/') || WITHOUT_TOKEN.test(request.url)) {
    return next(request);
  }
  return next(withToken(request, token)).pipe(
    catchError((error: unknown) => {
      if (!(error instanceof HttpErrorResponse) || error.status !== 401) {
        return throwError(() => error);
      }
      return session.refresh().pipe(
        catchError(() => {
          session.clear();
          return throwError(() => error);
        }),
        switchMap((newToken) => next(withToken(request, newToken))),
      );
    }),
  );
};

function withToken(request: HttpRequest<unknown>, token: string): HttpRequest<unknown> {
  return request.clone({ setHeaders: { Authorization: `Bearer ${token}` } });
}
