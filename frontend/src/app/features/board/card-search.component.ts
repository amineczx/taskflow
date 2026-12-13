import { DatePipe } from '@angular/common';
import { Component, inject, output, signal, OnInit } from '@angular/core';
import { BoardService } from '../../core/api/board.service';
import { CardSummary, SearchCriteria } from '../../core/models';
import { ToastService } from '../../core/toast/toast.service';
import { DialogComponent } from '../../shared/components/dialog.component';
import { PagedList } from '../../shared/util/paged-list';
import { BoardStore } from './board.store';

/** Server side search, which also reaches the descriptions and the archived cards. */
@Component({
  selector: 'app-card-search',
  imports: [DialogComponent, DatePipe],
  template: `
    <app-dialog title="Rechercher une carte" (closed)="closed.emit()">
      <form class="stack" (submit)="search($event, text.value, archived.checked)">
        <input
          #text
          type="search"
          aria-label="Texte recherché"
          placeholder="Titre ou description"
          maxlength="100"
        />
        <label class="row">
          <input
            #archived
            type="checkbox"
            (change)="search($event, text.value, archived.checked)"
          />
          Cartes archivées
        </label>
        <button type="submit" class="button primary">Rechercher</button>
      </form>
      <ul>
        @for (card of results.items(); track card.id) {
          <li>
            <button type="button" (click)="opened.emit(card.id)">
              <span>{{ card.title }}</span>
              @if (card.dueDate) {
                <span class="badge">{{ card.dueDate | date: 'd MMM' }}</span>
              }
            </button>
          </li>
        } @empty {
          @if (!results.loading()) {
            <li class="muted">Aucune carte trouvée.</li>
          }
        }
      </ul>
      @if (results.hasMore()) {
        <button type="button" class="button small" (click)="results.loadMore()">
          Charger plus
        </button>
      }
    </app-dialog>
  `,
  styles: `
    ul {
      list-style: none;
      padding: 0;
    }
    li button {
      display: flex;
      justify-content: space-between;
      gap: 0.5rem;
      width: 100%;
      padding: 0.5rem;
      border: 0;
      border-bottom: 1px solid var(--border);
      background: none;
      text-align: left;
      cursor: pointer;
    }
    li button:hover {
      background: var(--surface-2);
    }
  `,
})
export class CardSearchComponent implements OnInit {
  private readonly boards = inject(BoardService);
  private readonly store = inject(BoardStore);
  private readonly toasts = inject(ToastService);

  readonly closed = output<void>();
  readonly opened = output<number>();

  private readonly criteria = signal<SearchCriteria>({ archived: false });
  protected readonly results = new PagedList<CardSummary>(
    (page) => this.boards.search(this.store.board()!.board.id, this.criteria(), page),
    (error) => this.toasts.failure(error),
  );

  ngOnInit(): void {
    this.results.reload();
  }

  protected search(event: Event, text: string, archived: boolean): void {
    event.preventDefault();
    this.criteria.set({ q: text.trim(), archived });
    this.results.items.set([]);
    this.results.reload();
  }
}
