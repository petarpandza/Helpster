import { CommonModule } from '@angular/common';
import {
  Component,
  EventEmitter,
  Input,
  OnChanges,
  Output,
  SimpleChanges,
} from '@angular/core';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatTooltipModule } from '@angular/material/tooltip';
import { ArticleResponse } from '../../../core/api/v1/model/articleResponse';
import { ProjectResponse } from '../../../core/api/v1/model/projectResponse';
import { TicketResponse } from '../../../core/api/v1/model/ticketResponse';
import { ArticleService } from '../../../services/article.service';
import { NotificationService } from '../../../services/notification.service';
import { AnswerDraftArticleComponent } from './answer-draft-article/answer-draft-article.component';
import { SupplementDraftArticleComponent } from './supplement-draft-article/supplement-draft-article.component';
import { HelpsterConstants } from '../../../helpster.constants';

@Component({
  selector: 'app-tickets-overview-tab',
  standalone: true,
  imports: [CommonModule, MatTooltipModule, MatPaginatorModule, AnswerDraftArticleComponent, SupplementDraftArticleComponent],
  templateUrl: './tickets-overview-tab.component.html',
  styleUrl: './tickets-overview-tab.component.scss',
})
export class TicketsOverviewTabComponent implements OnChanges {
  constructor(
    private readonly articleService: ArticleService,
    private readonly notificationService: NotificationService,
  ) {}

  @Input() tickets: TicketResponse[] = [];
  @Input() totalCount = 0;
  @Input() pageIndex = 0;
  @Input() pageSize = 25;
  @Input() focusedTicket: TicketResponse | null = null;
  @Output() pageChange = new EventEmitter<number>();
  @Output() selectedTicketChange = new EventEmitter<TicketResponse | null>();
  @Output() ticketUpdated = new EventEmitter<TicketResponse>();
  selectedTicketId: number | null = null;
  articles: ArticleResponse[] = [];
  isLoadingArticles = false;
  projectForSelectedTicket: ProjectResponse = {};

  get selectedTicket(): TicketResponse | null {
    if (this.selectedTicketId === null) {
      return null;
    }
    const pageTicket = this.tickets.find((ticket) => ticket.id === this.selectedTicketId);
    if (pageTicket) {
      return pageTicket;
    }
    return this.focusedTicket?.id === this.selectedTicketId ? this.focusedTicket : null;
  }

  private updateProjectForSelectedTicket(): void {
    const ticket = this.selectedTicket;
    if (!ticket) {
      this.projectForSelectedTicket = {};
      return;
    }
    if (this.projectForSelectedTicket.id === ticket.projectId) {
      return;
    }
    this.projectForSelectedTicket = {
      id: ticket.projectId,
      shortName: ticket.projectShortName,
    };
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (this.selectFocusedTicket()) {
      return;
    }

    if (!changes['tickets']) {
      return;
    }

    if (!this.tickets.length) {
      if (this.focusedTicket?.id !== null && this.focusedTicket?.id !== undefined) {
        this.selectedTicketId = this.focusedTicket.id;
        this.updateProjectForSelectedTicket();
        this.selectedTicketChange.emit(this.selectedTicket);
        this.loadArticlesForSelectedTicket();
        return;
      }

      this.selectedTicketId = null;
      this.articles = [];
      this.isLoadingArticles = false;
      this.updateProjectForSelectedTicket();
      this.selectedTicketChange.emit(null);
      return;
    }

    const selectedTicketStillExists = this.tickets.some(
      (ticket) => ticket.id === this.selectedTicketId,
    );

    if (!selectedTicketStillExists) {
      if (this.focusedTicket?.id === this.selectedTicketId) {
        this.updateProjectForSelectedTicket();
        this.selectedTicketChange.emit(this.selectedTicket);
        this.loadArticlesForSelectedTicket();
        return;
      }

      this.selectedTicketId = this.tickets[0].id ?? null;
      this.updateProjectForSelectedTicket();
      this.selectedTicketChange.emit(this.selectedTicket);
      this.loadArticlesForSelectedTicket();
      return;
    }

    this.updateProjectForSelectedTicket();
    this.selectedTicketChange.emit(this.selectedTicket);
    this.loadArticlesForSelectedTicket();
  }

  private selectFocusedTicket(): boolean {
    if (this.focusedTicket?.id === null || this.focusedTicket?.id === undefined) {
      return false;
    }

    if (this.focusedTicket.id === this.selectedTicketId) {
      return false;
    }

    this.selectedTicketId = this.focusedTicket.id;
    this.updateProjectForSelectedTicket();
    this.selectedTicketChange.emit(this.selectedTicket);
    this.loadArticlesForSelectedTicket();
    return true;
  }

  selectTicket(ticket: TicketResponse): void {
    if (ticket.id === null || ticket.id === undefined) {
      return;
    }
    this.selectedTicketId = ticket.id;
    this.updateProjectForSelectedTicket();
    this.selectedTicketChange.emit(this.selectedTicket);
    this.loadArticlesForSelectedTicket();
  }

  onPage(e: PageEvent): void {
    this.pageChange.emit(e.pageIndex);
  }

  trackByTicketId(index: number, ticket: TicketResponse): number | string {
    return ticket.id ?? `ticket-${index}`;
  }

  isNewTicket(ticket: TicketResponse): boolean {
    return ticket.statusId === HelpsterConstants.STATUS_NEW_TICKET;
  }

  trackByArticleId(index: number, article: ArticleResponse): number | string {
    return article.id ?? `article-${index}`;
  }

  refreshSelectedTicketArticles(): void {
    this.loadArticlesForSelectedTicket();
  }

  onAnswerTicketSent(updatedTicket: TicketResponse): void {
    this.ticketUpdated.emit(updatedTicket);
    this.refreshSelectedTicketArticles();
  }

  onSupplementTicketSent(updatedTicket: TicketResponse): void {
    this.ticketUpdated.emit(updatedTicket);
    this.refreshSelectedTicketArticles();
  }

  onAnswerDraftDeleted(articleId: number): void {
    this.articles = this.articles.filter((a) => a.id !== articleId);
  }

  onAnswerDraftSaved(updated: ArticleResponse): void {
    const id = updated.id;
    if (id === null || id === undefined) {
      this.refreshSelectedTicketArticles();
      return;
    }
    const idx = this.articles.findIndex((a) => a.id === id);
    if (idx >= 0) {
      this.articles = [
        ...this.articles.slice(0, idx),
        updated,
        ...this.articles.slice(idx + 1),
      ];
    } else {
      this.refreshSelectedTicketArticles();
    }
  }

  getArticleTypeClass(article: ArticleResponse): string {
    const type = (article.articleTypeName ?? '').toLowerCase();
    if (type.includes('new ticket')) {
      return 'article--new-ticket';
    }
    if (type.includes('information change')) {
      return 'article--information-change';
    }
    if (type.includes('agent change')) {
      return 'article--agent-change';
    }
    if (type.includes('development')) {
      return 'article--development';
    }
    if (type.includes('additional info draft')) {
      return 'article--additional-info-draft';
    }
    if (type.includes('additional info')) {
      return 'article--additional-info';
    }
    if (type.includes('internal note')) {
      return 'article--internal';
    }
    if (type.includes('public note')) {
      return 'article--public-note';
    }
    if (type.includes('answer draft')) {
      return 'article--answer-draft';
    }
    if (type.includes('answer')) {
      return 'article--answer';
    }
    if (type.includes('worklog')) {
      return 'article--worklog';
    }

    return 'article--default';
  }

  private loadArticlesForSelectedTicket(): void {
    this.articles = [];

    if (this.selectedTicketId === null) {
      return;
    }

    this.isLoadingArticles = true;
    this.articleService.getArticlesForTicket(this.selectedTicketId).subscribe({
      next: (articles) => {
        this.articles = articles ?? [];
        this.isLoadingArticles = false;
      },
      error: (err: any) => {
        const errorMessage =
          err?.error?.message ??
          err?.message ??
          'Failed to load ticket articles.';
        this.notificationService.error(errorMessage);
        this.isLoadingArticles = false;
      },
    });
  }
}
