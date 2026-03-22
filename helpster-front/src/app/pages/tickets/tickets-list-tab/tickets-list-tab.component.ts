import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { TicketListTableComponent } from '../ticket-list-table/ticket-list-table.component';
import {  TicketService } from '../../../services/ticket.service';
import { TicketResponse } from '../../../core/api/v1/model/ticketResponse';

@Component({
  selector: 'app-tickets-list-tab',
  standalone: true,
  imports: [CommonModule, TicketListTableComponent],
  templateUrl: './tickets-list-tab.component.html',
  styleUrl: './tickets-list-tab.component.scss',
})
export class TicketsListTabComponent implements OnInit {
  private readonly ticketService = inject(TicketService);

  tickets: TicketResponse[] = [];
  isLoadingTickets = false;
  loadTicketsError: string | null = null;

  ngOnInit(): void {
    this.loadTickets({ projectId: 0 });
  }

  private loadTickets(query: { projectId: number }): void {
    this.isLoadingTickets = true;
    this.loadTicketsError = null;
    this.ticketService.getTickets(query).subscribe({
      next: (tickets) => {
        this.tickets = tickets ?? [];
        this.isLoadingTickets = false;
      },
      error: (err: any) => {
        this.loadTicketsError =
          err?.error?.message ?? err?.message ?? 'Failed to load tickets.';
        this.isLoadingTickets = false;
      },
    });
  }
}


