import { CommonModule } from '@angular/common';
import {
  Component,
  EventEmitter,
  Input,
  OnChanges,
  Output,
  SimpleChanges,
  inject,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatDialog } from '@angular/material/dialog';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Observable, filter, finalize, of, switchMap } from 'rxjs';
import {
  ArticleRequest,
  ArticleResponse,
  TicketResponse,
} from '../../../../core/api/v1';
import { HelpsterConstants } from '../../../../helpster.constants';
import { AccessRightsService } from '../../../../services/access-rights.service';
import { ArticleService } from '../../../../services/article.service';
import { NotificationService } from '../../../../services/notification.service';
import { TicketService } from '../../../../services/ticket.service';
import {
  ConfirmModalComponent,
  ConfirmModalData,
} from '../../../../ui/confirm-modal/confirm-modal.component';

@Component({
  selector: 'app-supplement-draft-article',
  standalone: true,
  imports: [CommonModule, FormsModule, MatTooltipModule],
  templateUrl: './supplement-draft-article.component.html',
  styleUrl: './supplement-draft-article.component.scss',
})
export class SupplementDraftArticleComponent implements OnChanges {
  private readonly accessRightsService = inject(AccessRightsService);
  private readonly articleService = inject(ArticleService);
  private readonly dialog = inject(MatDialog);
  private readonly notificationService = inject(NotificationService);
  private readonly ticketService = inject(TicketService);

  @Input({ required: true }) ticket!: TicketResponse;
  @Input({ required: true }) article!: ArticleResponse;

  @Output() articleSaved = new EventEmitter<ArticleResponse>();
  @Output() articleDeleted = new EventEmitter<number>();
  @Output() ticketSupplemented = new EventEmitter<TicketResponse>();

  draftText = '';
  isSavingDraft = false;
  isSending = false;
  isDeleting = false;
  readonly maxDraftLength = 5000;

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['article'] && this.article) {
      this.draftText = this.article.description ?? '';
    }
  }

  get isTicketAuthor(): boolean {
    const currentUserId = this.accessRightsService.getCurrentUserId();
    const clientId = this.ticket?.clientId;
    return (
      currentUserId !== null &&
      clientId !== null &&
      clientId !== undefined &&
      currentUserId === clientId
    );
  }

  get canEdit(): boolean {
    return this.isTicketAuthor && this.hasSupplementFunction;
  }

  get hasSupplementFunction(): boolean {
    const projectId = this.ticket?.projectId;
    if (!projectId) return false;
    return this.accessRightsService.hasFunctionOnProject(
      HelpsterConstants.FUNCTION_SUPPLEMENT_TICKET,
      projectId,
    );
  }

  get displayModifiedAt(): string | null {
    return this.article?.modifiedAt ?? this.article?.createdAt ?? null;
  }

  saveDraft(): void {
    if (!this.canEdit || this.isSavingDraft || this.isSending) {
      return;
    }
    const request = this.buildArticleEditRequest();
    if (!request) {
      return;
    }

    this.isSavingDraft = true;
    this.articleService
      .editArticle(request)
      .pipe(finalize(() => (this.isSavingDraft = false)))
      .subscribe({
        next: (updated) => {
          this.notificationService.success('Draft saved.');
          this.articleSaved.emit(updated);
        },
        error: (err: any) => {
          const errorMessage =
            err?.error?.message ?? err?.message ?? 'Failed to save draft.';
          this.notificationService.error(errorMessage);
        },
      });
  }

  deleteDraft(): void {
    if (!this.canEdit || this.isDeleting || this.isSending || this.isSavingDraft) {
      return;
    }
    const articleId = this.article?.id;
    if (articleId == null) {
      return;
    }

    this.dialog
      .open<ConfirmModalComponent, ConfirmModalData, boolean>(
        ConfirmModalComponent,
        {
          data: {
            title: 'Delete draft',
            description:
              'Are you sure you want to delete this draft? This action cannot be undone.',
            confirmLabel: 'Delete',
            tone: 'danger',
          },
        },
      )
      .afterClosed()
      .pipe(filter((confirmed): confirmed is true => confirmed === true))
      .subscribe(() => this.executeDeleteDraft(articleId));
  }

  private executeDeleteDraft(articleId: number): void {
    this.isDeleting = true;
    this.articleService
      .deleteArticle(articleId)
      .pipe(finalize(() => (this.isDeleting = false)))
      .subscribe({
        next: () => {
          this.notificationService.success('Draft deleted.');
          this.articleDeleted.emit(articleId);
        },
        error: (err: any) => {
          const errorMessage =
            err?.error?.message ?? err?.message ?? 'Failed to delete draft.';
          this.notificationService.error(errorMessage);
        },
      });
  }

  sendSupplement(): void {
    if (!this.canEdit || this.isSending || this.isSavingDraft) {
      return;
    }
    if (!this.draftText.trim()) {
      this.notificationService.error('Cannot send an empty supplement.');
      return;
    }
    const articleId = this.article?.id;
    if (articleId === null || articleId === undefined) {
      return;
    }

    this.dialog
      .open<ConfirmModalComponent, ConfirmModalData, boolean>(
        ConfirmModalComponent,
        {
          data: {
            title: 'Send supplement',
            description:
              'Are you sure you want to send this additional information? This action cannot be undone.',
            confirmLabel: 'Send',
          },
        },
      )
      .afterClosed()
      .pipe(filter((confirmed): confirmed is true => confirmed === true))
      .subscribe(() => this.executeSendSupplement(articleId));
  }

  private executeSendSupplement(articleId: number): void {
    let persist$: Observable<ArticleResponse | null>;
    if (this.draftNeedsPersist()) {
      const editRequest = this.buildArticleEditRequest();
      if (!editRequest) {
        return;
      }
      persist$ = this.articleService.editArticle(editRequest);
    } else {
      persist$ = of(null);
    }

    this.isSending = true;
    persist$
      .pipe(
        switchMap(() =>
          this.ticketService.supplementTicket({ articleId }),
        ),
        finalize(() => (this.isSending = false)),
      )
      .subscribe({
        next: (updatedTicket) => {
          this.notificationService.success('Additional information sent.');
          this.ticketSupplemented.emit(updatedTicket);
        },
        error: (err: any) => {
          const errorMessage =
            err?.error?.message ?? err?.message ?? 'Failed to send supplement.';
          this.notificationService.error(errorMessage);
        },
      });
  }

  private draftNeedsPersist(): boolean {
    return this.draftText !== (this.article.description ?? '');
  }

  private buildArticleEditRequest(): ArticleRequest | null {
    const articleId = this.article?.id;
    if (articleId === null || articleId === undefined) {
      return null;
    }
    const ticketId = this.article.ticketId ?? this.ticket.id;
    if (ticketId === null || ticketId === undefined) {
      this.notificationService.error('Missing ticket for this article.');
      return null;
    }
    return {
      id: articleId,
      title: this.article.title ?? '',
      description: this.draftText,
      ticketId,
      articleTypeId:
        this.article.articleTypeId ?? HelpsterConstants.ARTICLE_ADDITIONAL_INFO_DRAFT,
    };
  }
}
