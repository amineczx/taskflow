import { Injectable, InjectionToken, effect, inject, signal } from '@angular/core';
import { RxStomp, RxStompState } from '@stomp/rx-stomp';
import { Observable, filter, firstValueFrom, map, skip } from 'rxjs';
import { AuthService } from '../auth/auth.service';

export const STOMP_CLIENT = new InjectionToken<() => RxStomp>('STOMP_CLIENT', {
  providedIn: 'root',
  factory: () => () => new RxStomp(),
});

/** Seconds before expiry under which the token is renewed before connecting. */
const EXPIRY_MARGIN = 30;

/**
 * One WebSocket for the whole application. It connects on the first subscription, reconnects by
 * itself (resubscribing), and closes when the session ends.
 */
@Injectable({ providedIn: 'root' })
export class RealtimeService {
  private readonly auth = inject(AuthService);
  private readonly createClient = inject(STOMP_CLIENT);
  private client: RxStomp | null = null;

  private readonly open = signal(false);
  readonly connected = this.open.asReadonly();

  constructor() {
    effect(() => {
      if (!this.auth.isAuthenticated()) {
        this.disconnect();
      }
    });
  }

  watch<T>(destination: string): Observable<T> {
    return this.connect()
      .watch(destination)
      .pipe(map((message) => JSON.parse(message.body) as T));
  }

  /** Emits each time the connection comes back after a loss: messages may have been missed. */
  reconnections(): Observable<void> {
    return this.connect().connected$.pipe(
      filter((state) => state === RxStompState.OPEN),
      skip(1),
      map(() => undefined),
    );
  }

  disconnect(): void {
    void this.client?.deactivate();
    this.client = null;
    this.open.set(false);
  }

  private connect(): RxStomp {
    if (this.client) {
      return this.client;
    }
    const client = this.createClient();
    const protocol = location.protocol === 'https:' ? 'wss' : 'ws';
    client.configure({
      brokerURL: `${protocol}://${location.host}/ws`,
      reconnectDelay: 3000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      // runs before every attempt, so a reconnection never carries an expired token
      beforeConnect: async (stomp) => {
        const token = await this.freshToken();
        stomp.stompClient.connectHeaders = { Authorization: `Bearer ${token}` };
      },
    });
    client.connectionState$.subscribe((state) => this.open.set(state === RxStompState.OPEN));
    client.activate();
    this.client = client;
    return client;
  }

  private async freshToken(): Promise<string> {
    const token = this.auth.accessToken();
    if (!token || !isExpiring(token)) {
      return token ?? '';
    }
    try {
      return await firstValueFrom(this.auth.refresh(token));
    } catch {
      return token;
    }
  }
}

export function isExpiring(jwt: string, now = Date.now()): boolean {
  try {
    const payload = JSON.parse(atob(jwt.split('.')[1].replace(/-/g, '+').replace(/_/g, '/'))) as {
      exp: number;
    };
    return payload.exp * 1000 - now < EXPIRY_MARGIN * 1000;
  } catch {
    return false;
  }
}
