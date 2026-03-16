import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { OAuthService } from 'angular-oauth2-oidc';
import { Observable } from 'rxjs';
import { HelpsterConstants } from '../helpster.constants';

export type ProjectResponse = {
  id: number;
  shortName: string;
  longName: string;
  fields: ProjectFieldResponse[];
};

export type CreateProjectRequest = {
  shortName: string;
  longName: string;
  fields: string[];
};

export type CreateProjectResponse = {
  id: number;
};

export type ProjectFieldResponse = {
  id: number;
  name: string;
  hasValues: boolean;
};

export type AllocatedProjectResponse = ProjectResponse;

export type FieldValueAdminResponse = {
  id: number;
  name: string;
  projectShortName: string;
  fieldName: string;
  inUse: boolean;
};

export type CreateFieldValueRequest = {
  fieldId: number;
  name: string;
};

export type CreateFieldValueResponse = {
  id: number;
};

export type UpdateFieldValueRequest = {
  name: string;
};

@Injectable({ providedIn: 'root' })
export class ProjectService {
  private readonly http = inject(HttpClient);
  private readonly oauthService = inject(OAuthService);

  getAllProjects(): Observable<ProjectResponse[]> {
    const token = this.oauthService.getAccessToken();
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    return this.http.get<ProjectResponse[]>(
      `${HelpsterConstants.API_BASE_URL}/project/getAllProjects`,
      { headers }
    );
  }

  deleteProject(projectId: number): Observable<{ ok: boolean }> {
    const token = this.oauthService.getAccessToken();
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    return this.http.post<{ ok: boolean }>(
      `${HelpsterConstants.API_BASE_URL}/project/deleteProject/${projectId}`,
      {},
      { headers }
    );
  }

  createProject(
    request: CreateProjectRequest
  ): Observable<CreateProjectResponse> {
    const token = this.oauthService.getAccessToken();
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    return this.http.post<CreateProjectResponse>(
      `${HelpsterConstants.API_BASE_URL}/project/createProject`,
      request,
      { headers }
    );
  }

  getProjectFields(projectId: number): Observable<ProjectFieldResponse[]> {
    const token = this.oauthService.getAccessToken();
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    return this.http.get<ProjectFieldResponse[]>(
      `${HelpsterConstants.API_BASE_URL}/project/getProjectFields/${projectId}`,
      { headers }
    );
  }

  updateProject(
    projectId: number,
    request: CreateProjectRequest
  ): Observable<{ ok: boolean }> {
    const token = this.oauthService.getAccessToken();
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    return this.http.post<{ ok: boolean }>(
      `${HelpsterConstants.API_BASE_URL}/project/updateProject/${projectId}`,
      request,
      { headers }
    );
  }

  getAllocatedProjects(): Observable<AllocatedProjectResponse[]> {
    const token = this.oauthService.getAccessToken();
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    return this.http.get<AllocatedProjectResponse[]>(
      `${HelpsterConstants.API_BASE_URL}/project/getAllocatedProjects`,
      { headers }
    );
  }

  getFieldValues(projectId?: number): Observable<FieldValueAdminResponse[]> {
    const token = this.oauthService.getAccessToken();
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    let params = new HttpParams();
    if (projectId != null) {
      params = params.set('projectId', String(projectId));
    }

    return this.http.get<FieldValueAdminResponse[]>(
      `${HelpsterConstants.API_BASE_URL}/project/getFieldValues`,
      projectId != null ? { headers, params } : { headers }
    );
  }

  createFieldValue(
    request: CreateFieldValueRequest
  ): Observable<CreateFieldValueResponse> {
    const token = this.oauthService.getAccessToken();
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    return this.http.post<CreateFieldValueResponse>(
      `${HelpsterConstants.API_BASE_URL}/project/createFieldValue`,
      request,
      { headers }
    );
  }

  deleteFieldValue(fieldValueId: number): Observable<{ ok: boolean }> {
    const token = this.oauthService.getAccessToken();
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    return this.http.post<{ ok: boolean }>(
      `${HelpsterConstants.API_BASE_URL}/project/deleteFieldValue/${fieldValueId}`,
      {},
      { headers }
    );
  }

  updateFieldValue(
    fieldValueId: number,
    request: UpdateFieldValueRequest
  ): Observable<{ ok: boolean }> {
    const token = this.oauthService.getAccessToken();
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    return this.http.post<{ ok: boolean }>(
      `${HelpsterConstants.API_BASE_URL}/project/updateFieldValue/${fieldValueId}`,
      request,
      { headers }
    );
  }
}
