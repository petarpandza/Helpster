import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { TicketListTableComponent } from '../ticket-list-table/ticket-list-table.component';
import { TicketResponse, TicketSort } from '../../../core/api/v1';

@Component({
  selector: 'app-tickets-list-tab',
  standalone: true,
  imports: [CommonModule, TicketListTableComponent],
  templateUrl: './tickets-list-tab.component.html',
  styleUrl: './tickets-list-tab.component.scss',
})
export class TicketsListTabComponent {
  @Input() tickets: TicketResponse[] = [];
  @Input() totalCount = 0;
  @Input() pageIndex = 0;
  @Input() pageSize = 25;
  @Input() showProjectColumn = true;
  @Input() sort: TicketSort = {
    field: TicketSort.FieldEnum.CreatedAt,
    direction: TicketSort.DirectionEnum.Desc,
  };

  @Output() pageChange = new EventEmitter<number>();
  @Output() sortChange = new EventEmitter<TicketSort>();
}
