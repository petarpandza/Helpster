import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ProjectResponse, CreateProjectRequest, CreateProjectResponse, ProjectFieldResponse, FieldValueAdminResponse, CreateFieldValueRequest, CreateFieldValueResponse, UpdateFieldValueRequest, ProjectClientService } from '../core/api/v1';


export type AllocatedProjectResponse = ProjectResponse;

@Injectable({ providedIn: 'root' })
export class ProjectService {
  private readonly api = inject(ProjectClientService);

  getAllProjects(): Observable<ProjectResponse[]> {
    return this.api.getAllProjects();
  }

  deleteProject(projectId: number): Observable<{ ok: boolean }> {
    return this.api.deleteProject(projectId);
  }

  createProject(
    request: CreateProjectRequest
  ): Observable<CreateProjectResponse> {
    return this.api.createProject(request);
  }

  getProjectFields(projectId: number): Observable<ProjectFieldResponse[]> {
    return this.api.getProjectFields(projectId);
  }

  updateProject(
    projectId: number,
    request: CreateProjectRequest
  ): Observable<{ ok: boolean }> {
    return this.api.updateProject(projectId, request );
  }

  getAllocatedProjects(): Observable<AllocatedProjectResponse[]> {
    return this.api.getAllocatedProjects();
  }

  getFieldValues(projectId?: number): Observable<FieldValueAdminResponse[]> {
    return this.api.getFieldValues(projectId);
  }

  createFieldValue(
    request: CreateFieldValueRequest
  ): Observable<CreateFieldValueResponse> {
    return this.api.createFieldValue(request);
  }

  deleteFieldValue(fieldValueId: number): Observable<{ ok: boolean }> {
    return this.api.deleteFieldValue(fieldValueId);
  }

  updateFieldValue(
    fieldValueId: number,
    request: UpdateFieldValueRequest
  ): Observable<{ ok: boolean }> {
    return this.api.updateFieldValue(fieldValueId, request);
  }
}
