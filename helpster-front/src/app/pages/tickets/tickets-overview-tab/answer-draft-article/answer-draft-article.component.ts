import { CommonModule } from '@angular/common';
import {
  Component,
  EventEmitter,
  Input,
  OnChanges,
  OnInit,
  Output,
  SimpleChanges,
  inject,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatDialog } from '@angular/material/dialog';
import { MatTooltipModule } from '@angular/material/tooltip';
import { Observable, filter, finalize, of, switchMap } from 'rxjs';
import {
  AnswerTemplateResponse,
  AnswerTicketRequest,
  ArticleRequest,
  ArticleResponse,
  ProjectResponse,
  TicketResponse,
} from '../../../../core/api/v1';
import { HelpsterConstants } from '../../../../helpster.constants';
import { AccessRightsService } from '../../../../services/access-rights.service';
import { AnswerTemplateService } from '../../../../services/answer-template.service';
import { ArticleService } from '../../../../services/article.service';
import { NotificationService } from '../../../../services/notification.service';
import { TicketService } from '../../../../services/ticket.service';
import {
  ConfirmModalComponent,
  ConfirmModalData,
} from '../../../../ui/confirm-modal/confirm-modal.component';

@Component({
  selector: 'app-answer-draft-article',
  standalone: true,
  imports: [CommonModule, FormsModule, MatTooltipModule],
  templateUrl: './answer-draft-article.component.html',
  styleUrl: './answer-draft-article.component.scss',
})
export class AnswerDraftArticleComponent implements OnChanges, OnInit {
  readonly AnswerTypeEnum = AnswerTicketRequest.AnswerTypeEnum;

  private readonly accessRightsService = inject(AccessRightsService);
  private readonly answerTemplateService = inject(AnswerTemplateService);
  private readonly articleService = inject(ArticleService);
  private readonly dialog = inject(MatDialog);
  private readonly notificationService = inject(NotificationService);
  private readonly ticketService = inject(TicketService);

  @Input({ required: true }) ticket!: TicketResponse;
  @Input({ required: true }) article!: ArticleResponse;
  @Input({ required: true }) project!: ProjectResponse;

  @Output() articleSaved = new EventEmitter<ArticleResponse>();
  @Output() articleDeleted = new EventEmitter<number>();
  @Output() ticketAnswered = new EventEmitter<TicketResponse>();

  draftText = '';
  answerType: AnswerTicketRequest.AnswerTypeEnum =
    AnswerTicketRequest.AnswerTypeEnum.Answer;
  isSavingDraft = false;
  isSending = false;
  isDeleting = false;

  templates: AnswerTemplateResponse[] = [];
  selectedTemplateId: string = '';
  private loadedProjectId: number | null = null;

  ngOnInit(): void {
    this.tryLoadTemplates();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['article'] && this.article) {
      this.draftText = this.article.description ?? '';
      this.answerType = AnswerTicketRequest.AnswerTypeEnum.Answer;
    }
    if (changes['project']) {
      this.tryLoadTemplates();
    }
  }

  private tryLoadTemplates(): void {
    const projectId = this.project!.id!;
    if (projectId == null || projectId === this.loadedProjectId) {
      return;
    }
    this.loadedProjectId = projectId;
    this.answerTemplateService.getTemplatesForProject(projectId).subscribe({
      next: (templates) => (this.templates = templates),
      error: () => (this.templates = []),
    });
  }

  onTemplateSelected(templateId: string): void {
    if (!templateId) {
      return;
    }

    const template = this.templates.find((t) => t.id === +templateId);
    if (!template) {
      return;
    }

    if (this.draftText.trim().length > 0) {
      this.dialog
        .open<ConfirmModalComponent, ConfirmModalData, boolean>(
          ConfirmModalComponent,
          {
            data: {
              title: 'Replace text',
              description:
                'The current text will be replaced with the selected template. Continue?',
              confirmLabel: 'Replace',
              tone: 'danger',
            },
          },
        )
        .afterClosed()
        .subscribe((confirmed) => {
          if (confirmed === true) {
            this.draftText = template.content ?? '';
            this.selectedTemplateId = '';
          }
        });
    } else {
      this.draftText = template.content ?? '';
      this.selectedTemplateId = '';
    }
  }

  applyTemplate() {}

  get isCurrentAgent(): boolean {
    const currentUserId = this.accessRightsService.getCurrentUserId();
    const agentId = this.ticket?.agentId;
    return (
      currentUserId !== null &&
      agentId !== null &&
      agentId !== undefined &&
      currentUserId === agentId
    );
  }

  get displayModifiedAt(): string | null {
    return this.article?.modifiedAt ?? this.article?.createdAt ?? null;
  }

  saveDraft(): void {
    if (!this.isCurrentAgent || this.isSavingDraft || this.isSending) {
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
    if (!this.isCurrentAgent || this.isDeleting || this.isSending || this.isSavingDraft) {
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

  sendAnswer(): void {
    if (!this.isCurrentAgent || this.isSending || this.isSavingDraft) {
      return;
    }
    if (!this.draftText.trim()) {
      this.notificationService.error('Cannot send an empty answer.');
      return;
    }
    const articleId = this.article?.id;
    if (articleId === null || articleId === undefined) {
      return;
    }

    const answerType = this.answerType;
    if (
      !Object.values(AnswerTicketRequest.AnswerTypeEnum).includes(
        answerType as AnswerTicketRequest.AnswerTypeEnum,
      )
    ) {
      this.notificationService.error('Choose an answer type.');
      return;
    }

    this.dialog
      .open<ConfirmModalComponent, ConfirmModalData, boolean>(
        ConfirmModalComponent,
        {
          data: {
            title: 'Send answer',
            description:
              'Are you sure you want to send this answer? This action cannot be undone.',
            confirmLabel: 'Send',
          },
        },
      )
      .afterClosed()
      .pipe(filter((confirmed): confirmed is true => confirmed === true))
      .subscribe(() => this.executeSendAnswer(articleId, answerType));
  }

  private executeSendAnswer(
    articleId: number,
    answerType: AnswerTicketRequest.AnswerTypeEnum,
  ): void {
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
          this.ticketService.answerTicket({
            articleId,
            answerType: answerType as AnswerTicketRequest.AnswerTypeEnum,
          }),
        ),
        finalize(() => (this.isSending = false)),
      )
      .subscribe({
        next: (updatedTicket) => {
          this.notificationService.success('Answer sent.');
          this.ticketAnswered.emit(updatedTicket);
        },
        error: (err: any) => {
          const errorMessage =
            err?.error?.message ?? err?.message ?? 'Failed to send answer.';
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
        this.article.articleTypeId ?? HelpsterConstants.ARTICLE_ANSWER_DRAFT,
    };
  }
}
