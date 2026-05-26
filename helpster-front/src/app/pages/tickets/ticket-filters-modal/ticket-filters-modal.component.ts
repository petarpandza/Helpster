import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import {
  MAT_DIALOG_DATA,
  MatDialogModule,
  MatDialogRef,
} from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { TicketStatusResponse } from '../../../core/api/v1';

export interface TicketFiltersModalData {
  statuses: TicketStatusResponse[];
  selectedStatusIds: number[];
}

export interface TicketFiltersModalResult {
  statusIds: number[];
}

@Component({
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatDialogModule,
    MatFormFieldModule,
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

  ngOnInit(): void {
    this.selectedStatusIds = [...this.data.selectedStatusIds];
  }

  clearFilters(): void {
    this.selectedStatusIds = [];
    this.apply();
  }

  apply(): void {
    this.dialogRef.close({ statusIds: [...this.selectedStatusIds] });
  }

  close(): void {
    this.dialogRef.close();
  }
}
