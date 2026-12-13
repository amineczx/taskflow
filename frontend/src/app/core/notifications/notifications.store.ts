import { Injectable, effect, inject, signal, untracked } from '@angular/core';
import { Subscription } from 'rxjs';
import { NotificationService } from '../api/notification.service';
import { AuthService } from '../auth/auth.service';
import { AppNotification } from '../models';
import { RealtimeService } from '../realtime/realtime.service';
import { ToastService } from '../toast/toast.service';
import { describeNotification } from './notification-text';
import { PagedList } from '../../shared/util/paged-list';

/** The notifications of the signed in user, kept up to date by the WebSocket. */
@Injectable({ providedIn: 'root' })
export class NotificationsStore {
  private readonly api = inject(NotificationService);
  private readonly auth = inject(AuthService);
  private readonly realtime = inject(RealtimeService);
  private readonly toasts = inject(ToastService);

  readonly unread = signal(0);
  readonly list = new PagedList<AppNotification>(
    (page) => this.api.list(page),
    (error) => this.toasts.failure(error),
  );

  private live = new Subscription();

  constructor() {
    effect(() => {
      const signedIn = this.auth.isAuthenticated();
      untracked(() => (signedIn ? this.start() : this.stop()));
    });
  }

  open(notification: AppNotification): void {
    if (notification.read) {
      return;
    }
    this.setRead((item) => item.id === notification.id);
    this.unread.update((count) => Math.max(0, count - 1));
    this.api.markRead(notification.id).subscribe({ error: () => this.refresh() });
  }

  markAllRead(): void {
    this.setRead(() => true);
    this.unread.set(0);
    this.api.markAllRead().subscribe({ error: () => this.refresh() });
  }

  refresh(): void {
    this.api.unreadCount().subscribe({
      next: ({ count }) => this.unread.set(count),
      // the bell is not worth an error message: the next refresh will catch up
      error: () => undefined,
    });
    this.list.reload();
  }

  private start(): void {
    this.stop();
    this.refresh();
    this.live = this.realtime
      .watch<AppNotification>('/user/queue/notifications')
      .subscribe((notification) => {
        this.unread.update((count) => count + 1);
        this.list.items.update((items) => [notification, ...items]);
        this.list.total.update((total) => total + 1);
        this.toasts.info(describeNotification(notification));
      });
    this.live.add(this.realtime.reconnections().subscribe(() => this.refresh()));
  }

  private stop(): void {
    this.live.unsubscribe();
    this.unread.set(0);
    this.list.items.set([]);
    this.list.total.set(0);
  }

  private setRead(matches: (item: AppNotification) => boolean): void {
    this.list.items.update((items) =>
      items.map((item) => (matches(item) ? { ...item, read: true } : item)),
    );
  }
}
