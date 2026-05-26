import { Injectable } from '@angular/core';
import {
  CodebookClientService,
  TicketStatusResponse,
  UserFunctionResponse,
} from '../core/api/v1';
import { Observable } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class CodebookService {
  constructor(private readonly codebookClientService: CodebookClientService) {}

  getUserFunctions(): Observable<UserFunctionResponse[]> {
    return this.codebookClientService.getUserFunctions();
  }

  getTicketStatuses(): Observable<TicketStatusResponse[]> {
    return this.codebookClientService.getTicketStatuses();
  }
}
