import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  CreatedInvitation,
  Invitation,
  InvitationPreview,
  Member,
  Page,
  Role,
  Workspace,
} from '../models';
import { toParams } from './http-params';

@Injectable({ providedIn: 'root' })
export class WorkspaceService {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/workspaces';

  list(page = 0, size = 50): Observable<Page<Workspace>> {
    return this.http.get<Page<Workspace>>(this.url, { params: toParams({ page, size }) });
  }

  get(id: number): Observable<Workspace> {
    return this.http.get<Workspace>(`${this.url}/${id}`);
  }

  create(name: string): Observable<Workspace> {
    return this.http.post<Workspace>(this.url, { name });
  }

  rename(id: number, name: string): Observable<Workspace> {
    return this.http.patch<Workspace>(`${this.url}/${id}`, { name });
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }

  transfer(id: number, userId: number): Observable<void> {
    return this.http.post<void>(`${this.url}/${id}/transfer`, { userId });
  }

  members(id: number, page = 0): Observable<Page<Member>> {
    return this.http.get<Page<Member>>(`${this.url}/${id}/members`, {
      params: toParams({ page, size: 50 }),
    });
  }

  changeRole(id: number, userId: number, role: Role): Observable<Member> {
    return this.http.patch<Member>(`${this.url}/${id}/members/${userId}`, { role });
  }

  removeMember(id: number, userId: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}/members/${userId}`);
  }

  invitations(id: number, page = 0): Observable<Page<Invitation>> {
    return this.http.get<Page<Invitation>>(`${this.url}/${id}/invitations`, {
      params: toParams({ page, size: 50 }),
    });
  }

  invite(id: number, email: string, role: Role): Observable<CreatedInvitation> {
    return this.http.post<CreatedInvitation>(`${this.url}/${id}/invitations`, { email, role });
  }

  cancelInvitation(id: number, invitationId: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}/invitations/${invitationId}`);
  }

  previewInvitation(token: string): Observable<InvitationPreview> {
    return this.http.get<InvitationPreview>(`/api/invitations/${encodeURIComponent(token)}`);
  }

  acceptInvitation(token: string): Observable<{ workspaceId: number }> {
    return this.http.post<{ workspaceId: number }>(
      `/api/invitations/${encodeURIComponent(token)}/accept`,
      null,
    );
  }
}
