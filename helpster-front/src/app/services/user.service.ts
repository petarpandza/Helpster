import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { OAuthService } from 'angular-oauth2-oidc';
import { Observable } from 'rxjs';
import { HelpsterConstants } from '../helpster.constants';

export type CheckUserUniqueResponse = {
  emailTaken: boolean;
  usernameTaken: boolean;
};

export type CreateUserRequest = {
  firstName: string;
  lastName: string;
  email: string;
  username: string;
};

export type CreateUserResponse = {
  id: number;
  keycloakId: string;
};

export type UserResponse = {
  id: number;
  email: string;
  username: string;
  firstName: string;
  lastName: string;
  projectsIds: number[];
};

@Injectable({ providedIn: 'root' })
export class UserService {
  private readonly http = inject(HttpClient);
  private readonly oauthService = inject(OAuthService);

  checkUnique(
    email?: string,
    username?: string
  ): Observable<CheckUserUniqueResponse> {
    const token = this.oauthService.getAccessToken();
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    let params = new HttpParams();
    if (email) params = params.set('email', email);
    if (username) params = params.set('username', username);

    return this.http.get<CheckUserUniqueResponse>(
      `${HelpsterConstants.API_BASE_URL}/user/checkUnique`,
      { headers, params }
    );
  }

  createUser(request: CreateUserRequest): Observable<CreateUserResponse> {
    const token = this.oauthService.getAccessToken();
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    return this.http.post<CreateUserResponse>(
      `${HelpsterConstants.API_BASE_URL}/user/createUser`,
      request,
      { headers }
    );
  }

  getAllUsers(): Observable<UserResponse[]> {
    const token = this.oauthService.getAccessToken();
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    return this.http.get<UserResponse[]>(
      `${HelpsterConstants.API_BASE_URL}/user/getAllUsers`,
      { headers }
    );
  }

  deleteUser(userId: number): Observable<{ ok: boolean }> {
    const token = this.oauthService.getAccessToken();
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    return this.http.post<{ ok: boolean }>(
      `${HelpsterConstants.API_BASE_URL}/user/deleteUser/${userId}`,
      {},
      { headers }
    );
  }
}
