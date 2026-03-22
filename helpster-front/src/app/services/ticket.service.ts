import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { CreateTicketRequest, CreateTicketResponse, GetTicketsRequest, TicketClientService, TicketResponse } from '../core/api/v1';


@Injectable({ providedIn: 'root' })
export class TicketService {
  private readonly api = inject(TicketClientService);

  createTicket(request: CreateTicketRequest): Observable<CreateTicketResponse> {
    return this.api.createTicket(request);
  }

  getTickets(query: GetTicketsRequest): Observable<TicketResponse[]> {
    return this.api.getTickets(query);
  }
}
