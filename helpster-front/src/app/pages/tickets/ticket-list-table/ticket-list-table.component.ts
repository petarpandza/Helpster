import { CommonModule } from '@angular/common';
import { Component, Input } from '@angular/core';
import { TicketResponse } from '../../../services/ticket.service';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';

@Component({
  selector: 'app-ticket-list-table',
  standalone: true,
  imports: [CommonModule, MatPaginatorModule],
  templateUrl: './ticket-list-table.component.html',
  styleUrl: './ticket-list-table.component.scss',
})
export class TicketListTableComponent {
  private _tickets: TicketResponse[] = [];

  @Input()
  set tickets(value: TicketResponse[] | null | undefined) {
    this._tickets = value ?? [];
    this.pageIndex = 0;
  }
  get tickets(): TicketResponse[] {
    return this._tickets;
  }

  readonly pageSize = 25;
  pageIndex = 0; // 0-based (MatPaginator)

  get pagedTickets(): TicketResponse[] {
    const start = this.pageIndex * this.pageSize;
    return this._tickets.slice(start, start + this.pageSize);
  }

  onPage(e: PageEvent): void {
    // Page size is fixed to 25, but we still respect the paginator output.
    this.pageIndex = e.pageIndex;
  }

  trackById(_index: number, t: TicketResponse): string {
    return t.id;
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
    if (Number.isNaN(d.getTime())) return raw; // fallback if backend sends non-ISO

    const pad2 = (n: number) => String(n).padStart(2, '0');
    const dd = pad2(d.getDate());
    const mm = pad2(d.getMonth() + 1);
    const yyyy = d.getFullYear();
    const hh = pad2(d.getHours());
    const min = pad2(d.getMinutes());
    return `${dd}.${mm}.${yyyy} ${hh}:${min}`;
  }
}
