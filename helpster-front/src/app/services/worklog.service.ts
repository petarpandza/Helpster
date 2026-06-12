import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AddWorklogRequest,
  AddWorklogResponse,
  WorklogClientService,
  WorklogResponse,
} from '../core/api/v1';

@Injectable({ providedIn: 'root' })
export class WorklogService {
  constructor(private readonly worklogClientService: WorklogClientService) {}

  addWorklog(request: AddWorklogRequest): Observable<AddWorklogResponse> {
    return this.worklogClientService.addWorklog(request);
  }

  getWorklogByTicket(ticketId: number): Observable<WorklogResponse[]> {
    return this.worklogClientService.getWorklogByTicket(ticketId);
  }
}
