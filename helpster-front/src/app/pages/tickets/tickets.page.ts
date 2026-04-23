import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TicketResponse } from '../../core/api/v1';
import { TicketService } from '../../services/ticket.service';
import { NotificationService } from '../../services/notification.service';
import { TicketsListTabComponent } from './tickets-list-tab/tickets-list-tab.component';
import { TicketsOverviewTabComponent } from './tickets-overview-tab/tickets-overview-tab.component';

type TicketsView = 'list' | 'overview';
type TicketActionKey =
  | 'addNote'
  | 'answerTicket'
  | 'supplementTicket'
  | 'changeTicketInfo'
  | 'assignAgent'
  | 'sendToDevelopment';

interface TicketActionState {
  show: boolean;
  disabled: boolean;
}

@Component({
  selector: 'app-tickets-page',
  standalone: true,
  imports: [CommonModule, TicketsListTabComponent, TicketsOverviewTabComponent],
  templateUrl: './tickets.page.html',
  styleUrl: './tickets.page.scss',
})
export class TicketsPageComponent implements OnInit {
  private readonly ticketService = inject(TicketService);
  private readonly notificationService = inject(NotificationService);

  activeView: TicketsView = 'list';
  tickets: TicketResponse[] = [];
  selectedOverviewTicket: TicketResponse | null = null;
  isLoadingTickets = false;
  readonly actionOrder: TicketActionKey[] = [
    'addNote',
    'answerTicket',
    'supplementTicket',
    'changeTicketInfo',
    'assignAgent',
    'sendToDevelopment',
  ];
  readonly actionMeta: Record<TicketActionKey, { icon: string; label: string }> = {
    addNote: { icon: 'note_add', label: 'Add note' },
    answerTicket: { icon: 'reply', label: 'Answer ticket' },
    supplementTicket: { icon: 'post_add', label: 'Supplement ticket' },
    changeTicketInfo: { icon: 'edit_square', label: 'Change ticket info' },
    assignAgent: { icon: 'person_add', label: 'Assign agent' },
    sendToDevelopment: { icon: 'bug_report', label: 'Send to development' },
  };
  actionStates: Record<TicketActionKey, TicketActionState> = this.createDefaultActionStates();

  ngOnInit(): void {
    this.loadTickets({ projectId: 0 });
  }

  setActiveView(view: TicketsView): void {
    this.activeView = view;
  }

  onOverviewTicketSelected(ticket: TicketResponse | null): void {
    this.selectedOverviewTicket = ticket;
    this.updateActionStates(ticket);
  }

  getActionState(action: TicketActionKey): TicketActionState {
    return this.actionStates[action];
  }

  private loadTickets(query: { projectId: number }): void {
    this.isLoadingTickets = true;
    this.ticketService.getTickets(query).subscribe({
      next: (tickets) => {
        this.tickets = tickets ?? [];
        this.isLoadingTickets = false;
        if (!this.tickets.length) {
          this.selectedOverviewTicket = null;
          this.actionStates = this.createDefaultActionStates();
        }
      },
      error: (err: any) => {
        const errorMessage =
          err?.error?.message ?? err?.message ?? 'Failed to load tickets.';
        this.notificationService.error(errorMessage);
        this.isLoadingTickets = false;
      },
    });
  }

  private createDefaultActionStates(): Record<TicketActionKey, TicketActionState> {
    return {
      addNote: { show: false, disabled: true },
      answerTicket: { show: false, disabled: true },
      supplementTicket: { show: false, disabled: true },
      changeTicketInfo: { show: false, disabled: true },
      assignAgent: { show: false, disabled: true },
      sendToDevelopment: { show: false, disabled: true },
    };
  }

  private updateActionStates(ticket: TicketResponse | null): void {
    if (!ticket) {
      this.actionStates = this.createDefaultActionStates();
      return;
    }

    const status = (ticket.status ?? '').toLowerCase();
    const isClosedTicket =
      status.includes('closed') || status.includes('resolved') || status.includes('done');

    this.actionStates = {
      addNote: { show: true, disabled: false },
      answerTicket: { show: true, disabled: isClosedTicket },
      supplementTicket: { show: true, disabled: isClosedTicket },
      changeTicketInfo: { show: true, disabled: isClosedTicket },
      assignAgent: { show: true, disabled: isClosedTicket },
      sendToDevelopment: {
        show: true,
        disabled: isClosedTicket || !ticket.projectShortName,
      },
    };
  }
}
