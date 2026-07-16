import { inject, Injectable } from '@angular/core';
import { HttpResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  AnswerTicketRequest,
  AssignAgentRequest,
  ChangeFieldValuesRequest,
  ChangeFieldValuesResponse,
  CreateTicketRequest,
  GetTicketsRequest,
  GetTicketsResponse,
  PrintTicketRequest,
  SendToDevelopmentRequest,
  SupplementTicketRequest,
  TicketClientService,
  TicketResponse,
} from '../core/api/v1';

@Injectable({ providedIn: 'root' })
export class TicketService {
  private readonly api = inject(TicketClientService);

  createTicket(request: CreateTicketRequest): Observable<void> {
    return this.api.createTicket(request);
  }

  getTickets(query: GetTicketsRequest): Observable<GetTicketsResponse> {
    return this.api.getTickets(query);
  }

  getTicket(ticketId: number): Observable<TicketResponse> {
    return this.api.getTicket(ticketId);
  }

  assignAgent(request: AssignAgentRequest): Observable<TicketResponse> {
    return this.api.assignAgent(request);
  }

  sendToDevelopment(
    request: SendToDevelopmentRequest,
  ): Observable<TicketResponse> {
    return this.api.sendToDevelopment(request);
  }

  answerTicket(request: AnswerTicketRequest): Observable<TicketResponse> {
    return this.api.answerTicket(request);
  }

  supplementTicket(
    request: SupplementTicketRequest,
  ): Observable<TicketResponse> {
    return this.api.supplementTicket(request);
  }

  changeFieldValues(
    request: ChangeFieldValuesRequest,
  ): Observable<ChangeFieldValuesResponse> {
    return this.api.changeFieldValues(request);
  }

  printTicket(request: PrintTicketRequest): Observable<HttpResponse<Blob>> {
    return this.api.printTicket(request, 'response', false, {
      httpHeaderAccept: 'application/pdf',
      transferCache: false,
    });
  }
}
