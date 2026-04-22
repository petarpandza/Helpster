import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TicketResponse } from '../../core/api/v1';
import { TicketService } from '../../services/ticket.service';
import { TicketsListTabComponent } from './tickets-list-tab/tickets-list-tab.component';
import { TicketsOverviewTabComponent } from './tickets-overview-tab/tickets-overview-tab.component';

type TicketsView = 'list' | 'overview';

@Component({
  selector: 'app-tickets-page',
  standalone: true,
  imports: [CommonModule, TicketsListTabComponent, TicketsOverviewTabComponent],
  templateUrl: './tickets.page.html',
  styleUrl: './tickets.page.scss',
})
export class TicketsPageComponent implements OnInit {
  private readonly ticketService = inject(TicketService);

  activeView: TicketsView = 'list';
  tickets: TicketResponse[] = [];
  isLoadingTickets = false;
  loadTicketsError: string | null = null;

  ngOnInit(): void {
    this.loadTickets({ projectId: 0 });
  }

  setActiveView(view: TicketsView): void {
    this.activeView = view;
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
