import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import {
  GetAgentWorkloadResponse,
  GetTicketStatusDistributionResponse,
  GetTicketsByFieldResponse,
  GetTicketsCreatedOverTimeResponse,
  GetTopTicketCreatorsResponse,
  StatisticsClientService,
  StatisticsRequest,
} from '../core/api/v1';

@Injectable({ providedIn: 'root' })
export class StatisticsService {
  private readonly api = inject(StatisticsClientService);

  getTicketStatusDistribution(
    request: StatisticsRequest,
  ): Observable<GetTicketStatusDistributionResponse> {
    return this.api.getTicketStatusDistribution(request);
  }

  getTicketsCreatedOverTime(
    request: StatisticsRequest,
  ): Observable<GetTicketsCreatedOverTimeResponse> {
    return this.api.getTicketsCreatedOverTime(request);
  }

  getTicketsByField(request: StatisticsRequest): Observable<GetTicketsByFieldResponse> {
    return this.api.getTicketsByField(request);
  }

  getAgentWorkload(request: StatisticsRequest): Observable<GetAgentWorkloadResponse> {
    return this.api.getAgentWorkload(request);
  }

  getTopTicketCreators(request: StatisticsRequest): Observable<GetTopTicketCreatorsResponse> {
    return this.api.getTopTicketCreators(request);
  }
}
