import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  MAT_DIALOG_DATA,
  MatDialogModule,
  MatDialogRef,
} from '@angular/material/dialog';
import { MatDatepickerModule } from '@angular/material/datepicker';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { TicketStatusResponse, UserResponse } from '../../../core/api/v1';

export interface TicketFiltersModalData {
  statuses: TicketStatusResponse[];
  selectedStatusIds: number[];
  creators: UserResponse[];
  selectedClientIds: number[];
  agents: UserResponse[];
  selectedAgentIds: number[];
  selectedCreatedAtStart: string;
  selectedCreatedAtEnd: string;
  showAgentFilter: boolean;
}

export interface TicketFiltersModalResult {
  statusIds: number[];
  createdAtStart: string;
  createdAtEnd: string;
  clientIds: number[];
  agentIds: number[];
}

@Component({
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatDialogModule,
    MatDatepickerModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
  ],
  templateUrl: './ticket-filters-modal.component.html',
  styleUrl: './ticket-filters-modal.component.scss',
})
export class TicketFiltersModalComponent implements OnInit {
  protected readonly data = inject<TicketFiltersModalData>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(
    MatDialogRef<TicketFiltersModalComponent, TicketFiltersModalResult>,
  );

  selectedStatusIds: number[] = [];
  createdAtStart: Date | null = null;
  createdAtEnd: Date | null = null;
  selectedClientIds: number[] = [];
  selectedAgentIds: number[] = [];

  ngOnInit(): void {
    this.selectedStatusIds = [...this.data.selectedStatusIds];
    this.createdAtStart = this.parseDateInput(this.data.selectedCreatedAtStart);
    this.createdAtEnd = this.parseDateInput(this.data.selectedCreatedAtEnd);
    this.selectedClientIds = [...this.data.selectedClientIds];
    this.selectedAgentIds = [...this.data.selectedAgentIds];
  }

  clearFilters(): void {
    this.selectedStatusIds = [];
    this.createdAtStart = null;
    this.createdAtEnd = null;
    this.selectedClientIds = [];
    this.selectedAgentIds = [];
    this.apply();
  }

  apply(): void {
    this.dialogRef.close({
      statusIds: [...this.selectedStatusIds],
      createdAtStart: this.formatDateInput(this.createdAtStart),
      createdAtEnd: this.formatDateInput(this.createdAtEnd),
      clientIds: [...this.selectedClientIds],
      agentIds: this.data.showAgentFilter ? [...this.selectedAgentIds] : [],
    });
  }

  close(): void {
    this.dialogRef.close();
  }

  userLabel(user: UserResponse): string {
    const name = [user.firstName, user.lastName].filter(Boolean).join(' ').trim();
    return name ? `${name} (${user.username})` : user.username ?? `User ${user.id}`;
  }

  private parseDateInput(value: string): Date | null {
    if (!value) {
      return null;
    }

    const [year, month, day] = value.split('-').map(Number);
    if (!year || !month || !day) {
      return null;
    }

    return new Date(year, month - 1, day);
  }

  private formatDateInput(value: Date | null): string {
    if (!value) {
      return '';
    }

    const year = value.getFullYear();
    const month = String(value.getMonth() + 1).padStart(2, '0');
    const day = String(value.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  }
}
