import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AnswerTemplateClientService,
  AnswerTemplateRequest,
  AnswerTemplateResponse,
} from '../core/api/v1';

@Injectable({ providedIn: 'root' })
export class AnswerTemplateService {
  private readonly api = inject(AnswerTemplateClientService);

  getTemplatesForProject(projectId: number): Observable<AnswerTemplateResponse[]> {
    return this.api.getTemplatesForProject(projectId);
  }

  getTemplatesForProjectAdmin(projectId: number): Observable<AnswerTemplateResponse[]> {
    return this.api.getTemplatesForProjectAdmin(projectId);
  }

  createAnswerTemplate(request: AnswerTemplateRequest): Observable<AnswerTemplateResponse> {
    return this.api.createAnswerTemplate(request);
  }

  updateAnswerTemplate(request: AnswerTemplateRequest): Observable<AnswerTemplateResponse> {
    return this.api.updateAnswerTemplate(request);
  }

  toggleAnswerTemplateStatus(id: number): Observable<AnswerTemplateResponse> {
    return this.api.toggleAnswerTemplateStatus(id);
  }

  deleteAnswerTemplate(id: number): Observable<{ ok: boolean }> {
    return this.api.deleteAnswerTemplate(id);
  }
}
