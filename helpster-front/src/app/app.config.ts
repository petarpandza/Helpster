import { APP_INITIALIZER, ApplicationConfig } from '@angular/core';
import { provideNativeDateAdapter } from '@angular/material/core';
import { provideRouter } from '@angular/router';
import { routes } from './app.routes';
import { provideAnimations } from '@angular/platform-browser/animations';
import {
  AuthConfig,
  OAuthService,
  provideOAuthClient,
} from 'angular-oauth2-oidc';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { backendAuthRetryInterceptor } from './interceptors/backend-auth-retry.interceptor';
import { HelpsterConstants } from './helpster.constants';
import { BASE_PATH } from './core/api/v1';
import { environment } from '../environments/environment';

export const authCodeFlowConfig: AuthConfig = {
  issuer: HelpsterConstants.KEYCLOAK_ISSUER_URI,
  tokenEndpoint: HelpsterConstants.KEYCLOAK_TOKEN_ENDPOINT,
  redirectUri: window.location.origin,
  clientId: HelpsterConstants.KEYCLOAK_CLIENT_ID,
  responseType: 'code',
  scope: 'openid profile email',
  showDebugInformation: true,
  preserveRequestedRoute: true,
};

function initializeOAuth(oauthService: OAuthService): Promise<void> {
  oauthService.configure(authCodeFlowConfig);
  oauthService.setupAutomaticSilentRefresh();
  return oauthService.loadDiscoveryDocumentAndLogin().then(() => undefined);
}

export const appConfig: ApplicationConfig = {
  providers: [
    provideRouter(routes),
    provideAnimations(),
    provideNativeDateAdapter(),
    provideHttpClient(withInterceptors([backendAuthRetryInterceptor])),
    {
      provide: BASE_PATH,
      useValue: environment.backendUrl + environment.apiPrefix
    },
    provideOAuthClient(),
    {
      provide: APP_INITIALIZER,
      useFactory: (oauthService: OAuthService) => () =>
        initializeOAuth(oauthService),
      multi: true,
      deps: [OAuthService],
    },
  ],
};
