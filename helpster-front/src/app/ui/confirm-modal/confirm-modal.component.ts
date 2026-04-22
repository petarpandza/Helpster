import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';

export type ConfirmTone = 'default' | 'danger';

export interface ConfirmModalData {
  title: string;
  description: string;
  confirmLabel?: string;
  cancelLabel?: string;
  confirmIcon?: string | null;
  tone?: ConfirmTone;
}

@Component({
  standalone: true,
  imports: [CommonModule, MatDialogModule],
  templateUrl: './confirm-modal.component.html',
  styleUrl: './confirm-modal.component.scss',
})
export class ConfirmModalComponent {
  protected readonly data = inject<ConfirmModalData>(MAT_DIALOG_DATA);
  private readonly dialogRef = inject(MatDialogRef<ConfirmModalComponent, boolean>);

  close(confirmed: boolean): void {
    this.dialogRef.close(confirmed);
  }
}
