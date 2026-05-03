import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { ArticleClientService, ArticleRequest, ArticleResponse } from '../core/api/v1';

@Injectable({ providedIn: 'root' })
export class ArticleService {
  constructor(private readonly articleClientService: ArticleClientService) {}

  getArticlesForTicket(ticketId: number): Observable<ArticleResponse[]> {
    return this.articleClientService.getArticlesForTicket(ticketId);
  }

  createArticle(request: ArticleRequest): Observable<ArticleResponse> {
    return this.articleClientService.createArticle(request);
  }
}
