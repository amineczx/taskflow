import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { User } from '../models';

@Injectable({ providedIn: 'root' })
export class ProfileService {
  private readonly http = inject(HttpClient);
  private readonly url = '/api/users/me';

  rename(username: string): Observable<User> {
    return this.http.patch<User>(this.url, { username });
  }

  changePassword(currentPassword: string, newPassword: string): Observable<void> {
    return this.http.put<void>(`${this.url}/password`, { currentPassword, newPassword });
  }

  deleteAccount(password: string): Observable<void> {
    return this.http.delete<void>(this.url, { body: { password } });
  }
}
