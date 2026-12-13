import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { Activity, Board, BoardDetail, CardSummary, Label, Page, SearchCriteria } from '../models';
import { toParams } from './http-params';

/** Boards, their lists and their labels. */
@Injectable({ providedIn: 'root' })
export class BoardService {
  private readonly http = inject(HttpClient);

  recent(size = 8): Observable<Page<Board>> {
    return this.http.get<Page<Board>>('/api/boards/recent', { params: toParams({ size }) });
  }

  ofWorkspace(workspaceId: number, archived: boolean, page = 0): Observable<Page<Board>> {
    return this.http.get<Page<Board>>(`/api/workspaces/${workspaceId}/boards`, {
      params: toParams({ archived, page, size: 50 }),
    });
  }

  create(workspaceId: number, title: string, color: string): Observable<Board> {
    return this.http.post<Board>(`/api/workspaces/${workspaceId}/boards`, { title, color });
  }

  get(boardId: number): Observable<BoardDetail> {
    return this.http.get<BoardDetail>(`/api/boards/${boardId}`);
  }

  update(boardId: number, title: string, color: string): Observable<Board> {
    return this.http.patch<Board>(`/api/boards/${boardId}`, { title, color });
  }

  setArchived(boardId: number, archived: boolean): Observable<Board> {
    const action = archived ? 'archive' : 'restore';
    return this.http.post<Board>(`/api/boards/${boardId}/${action}`, null);
  }

  delete(boardId: number): Observable<void> {
    return this.http.delete<void>(`/api/boards/${boardId}`);
  }

  activities(boardId: number, page = 0): Observable<Page<Activity>> {
    return this.http.get<Page<Activity>>(`/api/boards/${boardId}/activities`, {
      params: toParams({ page, size: 20 }),
    });
  }

  search(boardId: number, criteria: SearchCriteria, page = 0): Observable<Page<CardSummary>> {
    return this.http.get<Page<CardSummary>>(`/api/boards/${boardId}/cards`, {
      params: toParams({ ...criteria, page, size: 50 }),
    });
  }

  createList(boardId: number, title: string): Observable<unknown> {
    return this.http.post(`/api/boards/${boardId}/lists`, { title });
  }

  renameList(listId: number, title: string): Observable<unknown> {
    return this.http.patch(`/api/lists/${listId}`, { title });
  }

  moveList(listId: number, afterListId: number | null): Observable<unknown> {
    return this.http.put(`/api/lists/${listId}/position`, { afterListId });
  }

  deleteList(listId: number): Observable<void> {
    return this.http.delete<void>(`/api/lists/${listId}`);
  }

  createLabel(boardId: number, name: string, color: string): Observable<Label> {
    return this.http.post<Label>(`/api/boards/${boardId}/labels`, { name, color });
  }

  deleteLabel(labelId: number): Observable<void> {
    return this.http.delete<void>(`/api/labels/${labelId}`);
  }
}
