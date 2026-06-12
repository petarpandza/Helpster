import { CommonModule } from '@angular/common';
import { Component, inject, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { forkJoin } from 'rxjs';
import { ArticleResponse, TicketResponse, WorklogResponse } from '../../../core/api/v1';
import { HelpsterConstants } from '../../../helpster.constants';
import { AccessRightsService } from '../../../services/access-rights.service';
import { ArticleService } from '../../../services/article.service';
import { NotificationService } from '../../../services/notification.service';
import { WorklogService } from '../../../services/worklog.service';

export interface AddWorklogModalData {
  ticket: TicketResponse;
}

export interface AddWorklogModalResult {
  success: boolean;
}

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, MatDialogModule],
  templateUrl: './add-worklog-modal.component.html',
  styleUrl: './add-worklog-modal.component.scss',
})
export class AddWorklogModalComponent implements OnInit {
  protected readonly data = inject<AddWorklogModalData>(MAT_DIALOG_DATA);
  private readonly dialogRef =
    inject(MatDialogRef<AddWorklogModalComponent, AddWorklogModalResult>);
  private readonly worklogService = inject(WorklogService);
  private readonly articleService = inject(ArticleService);
  private readonly notification = inject(NotificationService);
  private readonly accessRightsService = inject(AccessRightsService);

  worklogArticles: ArticleResponse[] = [];
  totals: WorklogResponse[] = [];
  minutes: number | null = null;
  description = '';
  isLoading = false;
  isSubmitting = false;
  readonly maxDescriptionLength = 10000;

  ngOnInit(): void {
    this.loadWorklog();
  }

  get currentUserMinutes(): number {
    const currentUserId = this.accessRightsService.getCurrentUserId();
    if (currentUserId === null) {
      return 0;
    }
    return this.totals.find((total) => total.userId === currentUserId)?.minutes ?? 0;
  }

  get totalMinutes(): number {
    return this.totals.reduce((sum, total) => sum + (total.minutes ?? 0), 0);
  }

  get isNegativeEntry(): boolean {
    return (this.minutes ?? 0) < 0;
  }

  get canSubmit(): boolean {
    return (
      !this.isSubmitting &&
      !this.isLoading &&
      this.minutes !== null &&
      Number.isInteger(this.minutes) &&
      this.minutes !== 0
    );
  }

  onSubmit(): void {
    if (!this.canSubmit || this.minutes === null) {
      this.notification.error('Worklog minutes must be a whole number different than zero.');
      return;
    }

    if (this.isNegativeEntry && Math.abs(this.minutes) > this.currentUserMinutes) {
      this.notification.error('You cannot subtract more worklog than you have added on this ticket.');
      return;
    }

    this.isSubmitting = true;
    this.worklogService
      .addWorklog({
        ticketId: this.data.ticket.id!,
        minutes: this.minutes,
        description: this.description.trim() || undefined,
      })
      .subscribe({
        next: () => {
          this.isSubmitting = false;
          this.notification.success('Worklog added successfully.');
          this.dialogRef.close({ success: true });
        },
        error: (err: any) => {
          this.isSubmitting = false;
          this.notification.error(
            err?.error?.message ?? err?.message ?? 'Failed to add worklog.',
          );
        },
      });
  }

  private loadWorklog(): void {
    const ticketId = this.data.ticket.id;
    if (ticketId === null || ticketId === undefined) {
      return;
    }

    this.isLoading = true;
    forkJoin({
      articles: this.articleService.getArticlesForTicket(ticketId),
      totals: this.worklogService.getWorklogByTicket(ticketId),
    }).subscribe({
      next: ({ articles, totals }) => {
        this.worklogArticles = (articles ?? []).filter(
          (article) => article.articleTypeId === HelpsterConstants.ARTICLE_WORKLOG,
        );
        this.totals = totals ?? [];
        this.isLoading = false;
      },
      error: (err: any) => {
        this.isLoading = false;
        this.notification.error(
          err?.error?.message ?? err?.message ?? 'Failed to load worklog.',
        );
      },
    });
  }
}
