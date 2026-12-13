import { DatePipe } from '@angular/common';
import { Component, inject, output, OnInit } from '@angular/core';
import { BoardService } from '../../core/api/board.service';
import { Activity } from '../../core/models';
import { ToastService } from '../../core/toast/toast.service';
import { DialogComponent } from '../../shared/components/dialog.component';
import { describeActivity } from '../../shared/util/activity-text';
import { PagedList } from '../../shared/util/paged-list';
import { BoardStore } from './board.store';

@Component({
  selector: 'app-board-activity',
  imports: [DialogComponent, DatePipe],
  template: `
    <app-dialog title="Activité du tableau" (closed)="closed.emit()">
      <ul>
        @for (activity of history.items(); track activity.id) {
          <li>
            <span>
              <strong>{{ activity.actor?.username ?? 'Compte supprimé' }}</strong>
              {{ describe(activity) }}
            </span>
            <span class="muted">{{ activity.createdAt | date: 'd MMM, HH:mm' }}</span>
          </li>
        }
      </ul>
      @if (history.loading()) {
        <span class="spinner" role="progressbar" aria-label="Chargement"></span>
      }
      @if (history.hasMore()) {
        <button type="button" class="button small" (click)="history.loadMore()">Plus ancien</button>
      }
    </app-dialog>
  `,
  styles: `
    ul {
      list-style: none;
      margin: 0 0 0.75rem;
      padding: 0;
    }
    li {
      display: grid;
      padding: 0.45rem 0;
      border-bottom: 1px solid var(--border);
      overflow-wrap: anywhere;
    }
    .muted {
      font-size: 0.8rem;
    }
  `,
})
export class BoardActivityComponent implements OnInit {
  private readonly boards = inject(BoardService);
  private readonly store = inject(BoardStore);
  private readonly toasts = inject(ToastService);

  readonly closed = output<void>();

  protected readonly describe = describeActivity;
  protected readonly history = new PagedList<Activity>(
    (page) => this.boards.activities(this.store.board()!.board.id, page),
    (error) => this.toasts.failure(error),
  );

  ngOnInit(): void {
    this.history.reload();
  }
}
