import { DatePipe } from '@angular/common';
import { Component, ElementRef, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { AppNotification } from '../models';
import { describeNotification } from '../notifications/notification-text';
import { NotificationsStore } from '../notifications/notifications.store';

@Component({
  selector: 'app-notification-bell',
  imports: [DatePipe],
  host: {
    '(document:click)': 'closeFromOutside($event)',
    '(keydown.escape)': 'open.set(false)',
  },
  template: `
    <button
      type="button"
      class="icon-button bell"
      [attr.aria-expanded]="open()"
      [attr.aria-label]="'Notifications, ' + store.unread() + ' non lues'"
      (click)="open.set(!open())"
    >
      <span aria-hidden="true">🔔</span>
      @if (store.unread()) {
        <span class="count" aria-hidden="true">{{
          store.unread() > 99 ? '99+' : store.unread()
        }}</span>
      }
    </button>
    @if (open()) {
      <div class="menu" role="region" aria-label="Notifications">
        <div class="row spread head">
          <strong>Notifications</strong>
          <button type="button" class="link-button" (click)="store.markAllRead()">
            Tout marquer comme lu
          </button>
        </div>
        <ul>
          @for (notification of store.list.items(); track notification.id) {
            <li>
              <button type="button" [class.unread]="!notification.read" (click)="go(notification)">
                <span>{{ describe(notification) }}</span>
                <span class="muted">{{ notification.createdAt | date: 'd MMM, HH:mm' }}</span>
              </button>
            </li>
          } @empty {
            <li class="muted none">Rien de neuf.</li>
          }
        </ul>
        @if (store.list.hasMore()) {
          <button type="button" class="link-button" (click)="store.list.loadMore()">
            Voir plus
          </button>
        }
      </div>
    }
  `,
  styles: `
    :host {
      position: relative;
    }
    .bell {
      position: relative;
    }
    .count {
      position: absolute;
      top: -0.1rem;
      right: -0.2rem;
      min-width: 1.1rem;
      padding: 0 0.25rem;
      border-radius: 999px;
      background: #dc2626;
      color: #fff;
      font-size: 0.65rem;
      font-weight: 700;
    }
    .menu {
      position: absolute;
      top: calc(100% + 0.5rem);
      right: -6rem;
      z-index: 40;
      width: min(22rem, calc(100vw - 1.5rem));
      max-height: 70dvh;
      overflow-y: auto;
      padding: 0.75rem;
      border: 1px solid var(--border);
      border-radius: var(--radius);
      background: var(--surface);
      box-shadow: var(--shadow);
    }
    ul {
      list-style: none;
      margin: 0.5rem 0 0;
      padding: 0;
    }
    li button {
      display: grid;
      width: 100%;
      padding: 0.5rem;
      border: 0;
      border-radius: var(--radius);
      background: none;
      text-align: left;
      cursor: pointer;
      font-size: 0.9rem;
    }
    li button:hover {
      background: var(--surface-2);
    }
    li button.unread {
      border-left: 3px solid var(--accent);
      font-weight: 600;
    }
    li .muted {
      font-size: 0.75rem;
      font-weight: 400;
    }
    .none {
      padding: 0.5rem;
    }
  `,
})
export class NotificationBellComponent {
  protected readonly store = inject(NotificationsStore);
  private readonly router = inject(Router);
  private readonly element = inject<ElementRef<HTMLElement>>(ElementRef);

  protected readonly open = signal(false);
  protected readonly describe = describeNotification;

  protected go(notification: AppNotification): void {
    this.store.open(notification);
    this.open.set(false);
    void this.router.navigate(['/tableaux', notification.payload.boardId], {
      queryParams: { carte: notification.payload.cardId },
    });
  }

  protected closeFromOutside(event: Event): void {
    if (!this.element.nativeElement.contains(event.target as Node)) {
      this.open.set(false);
    }
  }
}
