import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import {
  GetTicketRegisterResponse,
  ReportRequest,
  ReportsClientService,
} from '../core/api/v1';

@Injectable({ providedIn: 'root' })
export class ReportsService {
  private readonly api = inject(ReportsClientService);

  getTicketRegister(request: ReportRequest): Observable<GetTicketRegisterResponse> {
    return this.api.getTicketRegister(request);
  }

  exportTicketRegister(request: ReportRequest): Observable<Blob> {
    return this.api.exportTicketRegister(request);
  }
}
