import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  Activity,
  CardDetail,
  CardSummary,
  CardUpdate,
  ChecklistItem,
  Comment,
  Page,
} from '../models';
import { toParams } from './http-params';

/** Cards and what hangs from them: labels, checklist, comments, history. */
@Injectable({ providedIn: 'root' })
export class CardService {
  private readonly http = inject(HttpClient);

  create(listId: number, title: string): Observable<CardSummary> {
    return this.http.post<CardSummary>(`/api/lists/${listId}/cards`, { title });
  }

  get(cardId: number): Observable<CardDetail> {
    return this.http.get<CardDetail>(`/api/cards/${cardId}`);
  }

  update(cardId: number, update: CardUpdate): Observable<CardDetail> {
    return this.http.put<CardDetail>(`/api/cards/${cardId}`, update);
  }

  move(cardId: number, listId: number, afterCardId: number | null): Observable<CardSummary> {
    return this.http.put<CardSummary>(`/api/cards/${cardId}/position`, { listId, afterCardId });
  }

  setArchived(cardId: number, archived: boolean): Observable<CardDetail> {
    const action = archived ? 'archive' : 'restore';
    return this.http.post<CardDetail>(`/api/cards/${cardId}/${action}`, null);
  }

  delete(cardId: number): Observable<void> {
    return this.http.delete<void>(`/api/cards/${cardId}`);
  }

  setLabel(cardId: number, labelId: number, present: boolean): Observable<CardDetail> {
    const url = `/api/cards/${cardId}/labels/${labelId}`;
    return present ? this.http.put<CardDetail>(url, null) : this.http.delete<CardDetail>(url);
  }

  addChecklistItem(cardId: number, text: string): Observable<ChecklistItem> {
    return this.http.post<ChecklistItem>(`/api/cards/${cardId}/checklist`, { text });
  }

  setChecklistItemDone(itemId: number, done: boolean): Observable<ChecklistItem> {
    return this.http.patch<ChecklistItem>(`/api/checklist/${itemId}`, { done });
  }

  removeChecklistItem(itemId: number): Observable<void> {
    return this.http.delete<void>(`/api/checklist/${itemId}`);
  }

  comments(cardId: number, page = 0): Observable<Page<Comment>> {
    return this.http.get<Page<Comment>>(`/api/cards/${cardId}/comments`, {
      params: toParams({ page, size: 50 }),
    });
  }

  addComment(cardId: number, content: string): Observable<Comment> {
    return this.http.post<Comment>(`/api/cards/${cardId}/comments`, { content });
  }

  editComment(commentId: number, content: string): Observable<Comment> {
    return this.http.patch<Comment>(`/api/comments/${commentId}`, { content });
  }

  deleteComment(commentId: number): Observable<void> {
    return this.http.delete<void>(`/api/comments/${commentId}`);
  }

  activities(cardId: number, page = 0): Observable<Page<Activity>> {
    return this.http.get<Page<Activity>>(`/api/cards/${cardId}/activities`, {
      params: toParams({ page, size: 20 }),
    });
  }
}
