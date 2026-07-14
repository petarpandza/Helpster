import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { TicketResponse, TicketSort } from '../../../core/api/v1';
import { HelpsterConstants } from '../../../helpster.constants';

@Component({
  selector: 'app-ticket-list-table',
  standalone: true,
  imports: [CommonModule, MatPaginatorModule],
  templateUrl: './ticket-list-table.component.html',
  styleUrl: './ticket-list-table.component.scss',
})
export class TicketListTableComponent {
  readonly sortField = TicketSort.FieldEnum;
  readonly sortDirection = TicketSort.DirectionEnum;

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

  get emptyColspan(): number {
    return this.showProjectColumn ? 6 : 5;
  }

  onPage(e: PageEvent): void {
    this.pageChange.emit(e.pageIndex);
  }

  toggleSort(field: TicketSort.FieldEnum): void {
    const direction =
      this.sort.field === field && this.sort.direction === TicketSort.DirectionEnum.Asc
        ? TicketSort.DirectionEnum.Desc
        : TicketSort.DirectionEnum.Asc;
    this.sortChange.emit({ field, direction });
  }

  sortIndicator(field: TicketSort.FieldEnum): string {
    if (this.sort.field !== field) {
      return '';
    }
    return this.sort.direction === TicketSort.DirectionEnum.Asc ? 'arrow_upward' : 'arrow_downward';
  }

  trackById(_index: number, t: TicketResponse): number {
    return t.id!;
  }

  isNewTicket(ticket: TicketResponse): boolean {
    return ticket.statusId === HelpsterConstants.STATUS_NEW_TICKET;
  }

  shortTitle(title: string, maxLen = 60): string {
    const trimmed = (title ?? '').trim();
    if (trimmed.length <= maxLen) return trimmed;
    return `${trimmed.slice(0, Math.max(0, maxLen - 1))}…`;
  }

  formatCreatedAt(createdAt: string | null | undefined): string {
    const raw = (createdAt ?? '').trim();
    if (!raw) return '';
    const d = new Date(raw);
    if (Number.isNaN(d.getTime())) return raw;

    const pad2 = (n: number) => String(n).padStart(2, '0');
    const dd = pad2(d.getDate());
    const mm = pad2(d.getMonth() + 1);
    const yyyy = d.getFullYear();
    const hh = pad2(d.getHours());
    const min = pad2(d.getMinutes());
    return `${dd}.${mm}.${yyyy} ${hh}:${min}`;
  }
}
