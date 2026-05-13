import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { TicketResponse } from '../../../core/api/v1';
import { ArticleService } from '../../../services/article.service';
import { NotificationService } from '../../../services/notification.service';
import { HelpsterConstants } from '../../../helpster.constants';

export interface AddNoteModalData {
  ticket: TicketResponse;
}

export interface AddNoteModalResult {
  success: boolean;
}

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, MatDialogModule],
  templateUrl: './add-note-modal.component.html',
  styleUrl: './add-note-modal.component.scss',
})
export class AddNoteModalComponent {
  protected readonly data = inject<AddNoteModalData>(MAT_DIALOG_DATA);
  private readonly dialogRef =
    inject(MatDialogRef<AddNoteModalComponent, AddNoteModalResult>);
  private readonly articleService = inject(ArticleService);
  private readonly notification = inject(NotificationService);

  noteText = '';
  noteType: 'public' | 'private' = 'private';
  isSubmitting = false;
  readonly maxNoteLength = 10000;

  onSubmit(): void {
    if (!this.noteText.trim()) {
      this.notification.error('Note text cannot be empty.');
      return;
    }

    this.isSubmitting = true;
    const articleTypeId =
      this.noteType === 'public'
        ? HelpsterConstants.ARTICLE_PUBLIC_NOTE
        : HelpsterConstants.ARTICLE_INTERNAL_NOTE;

    this.articleService
      .createArticle({
        ticketId: this.data.ticket.id!,
        articleTypeId,
        title: this.noteType === 'public' ? 'Public note' : 'Internal note',
        description: this.noteText.trim(),
      })
      .subscribe({
        next: () => {
          this.isSubmitting = false;
          this.notification.success('Note added successfully.');
          this.dialogRef.close({ success: true });
        },
        error: (err: any) => {
          this.isSubmitting = false;
          this.notification.error(
            err?.error?.message ?? err?.message ?? 'Failed to add note.',
          );
        },
      });
  }
}
