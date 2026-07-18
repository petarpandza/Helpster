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

  // ---- Ticket Statuses ----
  static readonly STATUS_NEW_TICKET = 1;
  static readonly STATUS_IN_ANALYSIS = 2;
  static readonly STATUS_IN_DEVELOPMENT = 3;
  static readonly STATUS_ADDITIONAL_INFO_REQUIRED = 4;
  static readonly STATUS_ANSWERED = 5;
  static readonly STATUS_CANCELLED = 6;
  static readonly STATUS_CLOSED = 7;

  // ---- Article Types ----
  static readonly ARTICLE_NEW_TICKET = 1;
  static readonly ARTICLE_AGENT_CHANGE = 2;
  static readonly ARTICLE_INFORMATION_CHANGE = 3;
  static readonly ARTICLE_DEVELOPMENT = 4;
  static readonly ARTICLE_ADDITIONAL_INFO_DRAFT = 5;
  static readonly ARTICLE_ADDITIONAL_INFO = 6;
  static readonly ARTICLE_INTERNAL_NOTE = 7;
  static readonly ARTICLE_PUBLIC_NOTE = 8;
  static readonly ARTICLE_ANSWER_DRAFT = 9;
  static readonly ARTICLE_ANSWER = 10;
  static readonly ARTICLE_WORKLOG = 11;

  // ---- User Functions ----
  static readonly FUNCTION_CREATE_TICKET = 4;
  static readonly FUNCTION_SUPPLEMENT_TICKET = 5;
  static readonly FUNCTION_TICKET_LIST = 6;
  static readonly FUNCTION_TICKET_OVERVIEW = 7;
  static readonly FUNCTION_CHANGE_TICKET_FIELDS = 8;
  static readonly FUNCTION_ASSIGN_AGENT = 9;
  static readonly FUNCTION_ADD_NOTE = 10;
  static readonly FUNCTION_SEND_TO_DEVELOPMENT = 11;
  static readonly FUNCTION_ANSWER_TICKET = 12;
  static readonly FUNCTION_ADD_WORKLOG = 13;
  static readonly FUNCTION_PRINT_TICKET = 14;
  static readonly FUNCTION_AUTO_ASSIGN_ENABLED = 15;
  static readonly FUNCTION_SEARCH = 16;
  static readonly FUNCTION_PROJECT_ADMIN = 17;
  static readonly FUNCTION_VIEW_PROJECT = 18;
  static readonly FUNCTION_FIELD_VALUE_ADMIN = 19;
  static readonly FUNCTION_TEMPLATE_ADMIN = 20;
  static readonly FUNCTION_USER_ADMIN = 21;
  static readonly FUNCTION_MY_STATISTICS = 22;
  static readonly FUNCTION_PROJECT_STATISTICS = 23;
  static readonly FUNCTION_TICKET_REGISTER_REPORT = 24;
  static readonly FUNCTION_AGENT_WORKLOAD_REPORT = 25;
}


