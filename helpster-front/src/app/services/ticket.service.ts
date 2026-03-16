import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { OAuthService } from 'angular-oauth2-oidc';
import { Observable } from 'rxjs';
import { HelpsterConstants } from '../helpster.constants';

export type CreateTicketRequest = {
  projectId: number;
  title: string;
  description: string;
  fieldValueIds: number[];
};

export type CreateTicketResponse = {
  id: string;
};

// Temporary DTO for Ticket list UI (listing endpoint will be wired later)
export type TicketResponse = {
  id: string;
  title: string;
  projectShortName: string;
  authorUsername: string;
  createdAt: string;
};

export type GetTicketsQuery = {
  projectId: number;
};

@Injectable({ providedIn: 'root' })
export class TicketService {
  private readonly http = inject(HttpClient);
  private readonly oauthService = inject(OAuthService);

  createTicket(request: CreateTicketRequest): Observable<CreateTicketResponse> {
    const token = this.oauthService.getAccessToken();
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    return this.http.post<CreateTicketResponse>(
      `${HelpsterConstants.API_BASE_URL}/ticket/createTicket`,
      request,
      { headers }
    );
  }

  getTickets(query: GetTicketsQuery): Observable<TicketResponse[]> {
    const token = this.oauthService.getAccessToken();
    const headers = new HttpHeaders({
      Authorization: `Bearer ${token}`,
    });

    return this.http.post<TicketResponse[]>(
      `${HelpsterConstants.API_BASE_URL}/ticket/getTickets`,
      query,
      { headers }
    );
  }
}
