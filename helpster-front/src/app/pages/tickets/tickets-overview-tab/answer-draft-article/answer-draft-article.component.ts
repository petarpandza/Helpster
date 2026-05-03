import { CommonModule } from '@angular/common';
import { Component, Input, OnChanges, SimpleChanges, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatTooltipModule } from '@angular/material/tooltip';
import { ArticleResponse, ProjectResponse, TicketResponse } from '../../../../core/api/v1';
import { AccessRightsService } from '../../../../services/access-rights.service';

@Component({
  selector: 'app-answer-draft-article',
  standalone: true,
  imports: [CommonModule, FormsModule, MatTooltipModule],
  templateUrl: './answer-draft-article.component.html',
  styleUrl: './answer-draft-article.component.scss',
})
export class AnswerDraftArticleComponent implements OnChanges {
  private readonly accessRightsService = inject(AccessRightsService);

  @Input({ required: true }) ticket!: TicketResponse;
  @Input({ required: true }) article!: ArticleResponse;
  @Input() project: ProjectResponse | null = null;

  draftText = '';
  /** UI only until send flow is wired */
  answerType = '';

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['article'] && this.article) {
      this.draftText = this.article.description ?? '';
    }
  }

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
}
