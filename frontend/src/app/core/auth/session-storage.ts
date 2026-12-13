import { Injectable } from '@angular/core';
import { User } from '../models';

export interface Session {
  accessToken: string;
  refreshToken: string;
  user: User;
}

const KEY = 'taskflow.session';

/** The session survives reloads and is shared by the tabs of the browser. */
@Injectable({ providedIn: 'root' })
export class SessionStorage {
  load(): Session | null {
    const raw = localStorage.getItem(KEY);
    if (!raw) {
      return null;
    }
    try {
      const session = JSON.parse(raw) as Partial<Session>;
      return session.accessToken && session.refreshToken && session.user
        ? (session as Session)
        : null;
    } catch {
      return null;
    }
  }

  save(session: Session | null): void {
    if (session) {
      localStorage.setItem(KEY, JSON.stringify(session));
    } else {
      localStorage.removeItem(KEY);
    }
  }

  /** Calls back when another tab signs in, out, or refreshes the tokens. */
  onExternalChange(callback: () => void): void {
    window.addEventListener('storage', (event) => {
      if (event.key === KEY || event.key === null) {
        callback();
      }
    });
  }
}
