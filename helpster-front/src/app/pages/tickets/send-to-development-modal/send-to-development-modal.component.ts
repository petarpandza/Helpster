import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { TicketResponse } from '../../../core/api/v1';
import { TicketService } from '../../../services/ticket.service';
import { NotificationService } from '../../../services/notification.service';

export interface SendToDevelopmentModalData {
  ticket: TicketResponse;
}

export interface SendToDevelopmentModalResult {
  updatedTicket: TicketResponse;
}

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, MatDialogModule],
  templateUrl: './send-to-development-modal.component.html',
  styleUrl: './send-to-development-modal.component.scss',
})
export class SendToDevelopmentModalComponent {
  protected readonly data = inject<SendToDevelopmentModalData>(MAT_DIALOG_DATA);
  private readonly dialogRef =
    inject(MatDialogRef<SendToDevelopmentModalComponent, SendToDevelopmentModalResult>);
  private readonly ticketService = inject(TicketService);
  private readonly notification = inject(NotificationService);

  developmentMessage = '';
  isSubmitting = false;
  readonly maxMessageLength = 5000;

  onSubmit(): void {
    this.isSubmitting = true;
    this.ticketService
      .sendToDevelopment({
        ticketId: this.data.ticket.id!,
        developmentMessage: this.developmentMessage.trim() || undefined,
      })
      .subscribe({
        next: (updatedTicket) => {
          this.isSubmitting = false;
          this.notification.success('Ticket sent to development.');
          this.dialogRef.close({ updatedTicket });
        },
        error: (err: any) => {
          this.isSubmitting = false;
          this.notification.error(
            err?.error?.message ?? err?.message ?? 'Failed to send ticket to development.',
          );
        },
      });
  }
}

