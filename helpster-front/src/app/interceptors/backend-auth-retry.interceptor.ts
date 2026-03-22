import { inject } from '@angular/core';
import {
  HttpEvent,
  HttpHandlerFn,
  HttpInterceptorFn,
  HttpRequest,
} from '@angular/common/http';
import { OAuthService } from 'angular-oauth2-oidc';
import { Observable, timer } from 'rxjs';
import { switchMap } from 'rxjs/operators';
import { HelpsterConstants } from '../helpster.constants';

const RETRY_HEADER = 'X-Auth-Retry';

function isBackendRequest(req: HttpRequest<unknown>): boolean {
  // Supports both absolute and relative API calls.
  return (
    // TODO replace with env
    req.url.startsWith(HelpsterConstants.API_BASE_URL) ||
    req.url.startsWith(HelpsterConstants.API_PREFIX)
  );
}

function hasBearer(req: HttpRequest<unknown>): boolean {
  const auth = req.headers.get('Authorization') ?? '';
  return auth.toLowerCase().startsWith('bearer ') && !auth.toLowerCase().startsWith('bearer null') && auth.trim().length > 7;
}

function withBearerIfPossible(
  req: HttpRequest<unknown>,
  oauth: OAuthService
): HttpRequest<unknown> {
  if (hasBearer(req)) return req;
  const token = oauth.getAccessToken();
  if (!token) return req;
  return req.clone({
    setHeaders: {
      Authorization: `Bearer ${token}`,
    },
  });
}

export const backendAuthRetryInterceptor: HttpInterceptorFn = (
  req: HttpRequest<unknown>,
  next: HttpHandlerFn
): Observable<HttpEvent<unknown>> => {
  const oauth = inject(OAuthService);

  if (!isBackendRequest(req)) {
    return next(req);
  }

  // If Authorization is missing, wait and retry once (to allow OAuth init to complete).
  if (!hasBearer(req) && !req.headers.has(RETRY_HEADER)) {
    return timer(1000).pipe(
      switchMap(() => {
        const retried = withBearerIfPossible(
          req.clone({ setHeaders: { [RETRY_HEADER]: '1' } }),
          oauth
        );
        return next(retried);
      })
    );
  }

  return next(withBearerIfPossible(req, oauth));
};
