import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';
import { TicketResponse } from '../../../core/api/v1/model/ticketResponse';

@Component({
  selector: 'app-tickets-overview-tab',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './tickets-overview-tab.component.html',
  styleUrl: './tickets-overview-tab.component.scss',
})
export class TicketsOverviewTabComponent {
  @Input() tickets: TicketResponse[] = [];
}


