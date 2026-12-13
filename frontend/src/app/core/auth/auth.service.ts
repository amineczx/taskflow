import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import {
  Observable,
  catchError,
  finalize,
  firstValueFrom,
  from,
  map,
  shareReplay,
  tap,
  throwError,
} from 'rxjs';
import { AuthResponse, User } from '../models';
import { Session, SessionStorage } from './session-storage';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly storage = inject(SessionStorage);

  private readonly session = signal<Session | null>(this.storage.load());
  private refreshing$: Observable<string> | null = null;

  readonly user = computed(() => this.session()?.user ?? null);
  readonly isAuthenticated = computed(() => this.session() !== null);

  constructor() {
    this.storage.onExternalChange(() => this.session.set(this.storage.load()));
  }

  accessToken(): string | null {
    return this.session()?.accessToken ?? null;
  }

  login(email: string, password: string): Observable<User> {
    return this.open(this.http.post<AuthResponse>('/api/auth/login', { email, password }));
  }

  register(email: string, username: string, password: string): Observable<User> {
    return this.open(
      this.http.post<AuthResponse>('/api/auth/register', { email, username, password }),
    );
  }

  logout(): Observable<void> {
    const refreshToken = this.session()?.refreshToken;
    this.clear();
    return refreshToken
      ? this.http.post<void>('/api/auth/logout', { refreshToken })
      : from(Promise.resolve());
  }

  /** Forgets the session on this browser, without calling the server. */
  clear(): void {
    this.store(null);
  }

  updateUser(user: User): void {
    const current = this.session();
    if (current) {
      this.store({ ...current, user });
    }
  }

  /**
   * Returns an access token to replace {@code staleToken}. Requests failing at the same time share a
   * single call: a refresh token can only be used once.
   */
  refresh(staleToken: string | null): Observable<string> {
    this.refreshing$ ??= from(this.exclusively(() => this.rotate(staleToken))).pipe(
      finalize(() => (this.refreshing$ = null)),
      shareReplay(1),
    );
    return this.refreshing$;
  }

  private async rotate(staleToken: string | null): Promise<string> {
    const stored = this.storage.load();
    if (!stored) {
      throw new Error('No session');
    }
    // another tab already did it: use its tokens
    if (stored.accessToken !== staleToken) {
      this.session.set(stored);
      return stored.accessToken;
    }
    return firstValueFrom(
      this.http.post<AuthResponse>('/api/auth/refresh', { refreshToken: stored.refreshToken }).pipe(
        tap((response) => this.store(this.toSession(response))),
        map((response) => response.accessToken),
        catchError((error: HttpErrorResponse) => {
          if (error.status === 401) {
            this.clear();
          }
          return throwError(() => error);
        }),
      ),
    );
  }

  // the tabs share the refresh token, so they must take turns using it
  private exclusively<T>(task: () => Promise<T>): Promise<T> {
    return navigator.locks ? navigator.locks.request('taskflow.refresh', task) : task();
  }

  private open(request: Observable<AuthResponse>): Observable<User> {
    return request.pipe(
      tap((response) => this.store(this.toSession(response))),
      map((response) => response.user),
    );
  }

  private toSession({ accessToken, refreshToken, user }: AuthResponse): Session {
    return { accessToken, refreshToken, user };
  }

  private store(session: Session | null): void {
    this.storage.save(session);
    this.session.set(session);
  }
}
