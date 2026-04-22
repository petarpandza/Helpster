import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';
import { TicketListTableComponent } from '../ticket-list-table/ticket-list-table.component';
import { TicketResponse } from '../../../core/api/v1/model/ticketResponse';

@Component({
  selector: 'app-tickets-list-tab',
  standalone: true,
  imports: [CommonModule, TicketListTableComponent],
  templateUrl: './tickets-list-tab.component.html',
  styleUrl: './tickets-list-tab.component.scss',
})
export class TicketsListTabComponent {
  @Input() tickets: TicketResponse[] = [];
}


