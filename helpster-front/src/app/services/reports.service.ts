import { inject, Injectable } from '@angular/core';
import { HttpResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ReportRequest, ReportsClientService } from '../core/api/v1';

@Injectable({ providedIn: 'root' })
export class ReportsService {
  private readonly api = inject(ReportsClientService);

  exportTicketRegister(request: ReportRequest): Observable<HttpResponse<Blob>> {
    return this.api.exportTicketRegister(request, 'response', false, {
      transferCache: false,
    });
  }

  exportAgentWorkload(request: ReportRequest): Observable<HttpResponse<Blob>> {
    return this.api.exportAgentWorkload(request, 'response', false, {
      transferCache: false,
    });
  }
}
