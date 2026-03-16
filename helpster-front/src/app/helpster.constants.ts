export class HelpsterConstants {
  // ---- App URLs ----
  static readonly FRONTEND_URL = 'http://localhost:4200';
  static readonly BACKEND_URL = 'http://localhost:8080';
  static readonly API_PREFIX = '/api';

  static readonly API_BASE_URL = `${HelpsterConstants.BACKEND_URL}${HelpsterConstants.API_PREFIX}`;

  // ---- Keycloak / OIDC ----
  static readonly KEYCLOAK_BASE_URL = 'http://localhost:8180';
  static readonly KEYCLOAK_REALM = 'fer';
  static readonly KEYCLOAK_ISSUER_URI = `${HelpsterConstants.KEYCLOAK_BASE_URL}/realms/${HelpsterConstants.KEYCLOAK_REALM}`;
  static readonly KEYCLOAK_TOKEN_ENDPOINT = `${HelpsterConstants.KEYCLOAK_ISSUER_URI}/protocol/openid-connect/token`;
  static readonly KEYCLOAK_CLIENT_ID = 'helpster';

  // ---- API endpoints (relative to API_BASE_URL) ----
  static readonly API = {
    project: {
      getAllProjects: '/project/getAllProjects',
    },
    ticket: {
      createTicket: '/ticket/createTicket',
    },
  } as const;
}


