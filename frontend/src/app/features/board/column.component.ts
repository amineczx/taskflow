import { CdkDrag, CdkDragDrop, CdkDragHandle, CdkDropList } from '@angular/cdk/drag-drop';
import {
  Component,
  ElementRef,
  computed,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { BoardService } from '../../core/api/board.service';
import { CardService } from '../../core/api/card.service';
import { CardSummary, Column, Label } from '../../core/models';
import { BoardStore } from './board.store';
import { CardTileComponent } from './card-tile.component';

export interface CardKeyMove {
  card: CardSummary;
  key: string;
}

@Component({
  selector: 'app-column',
  imports: [CdkDropList, CdkDrag, CdkDragHandle, CardTileComponent],
  template: `
    <header cdkDragHandle [cdkDragHandleDisabled]="!store.canEditStructure()">
      @if (renaming()) {
        <input
          #rename
          aria-label="Titre de la colonne"
          [value]="column().title"
          (keydown.enter)="saveTitle(rename.value)"
          (keydown.escape)="renaming.set(false)"
          (blur)="saveTitle(rename.value)"
        />
      } @else {
        <h2
          [attr.tabindex]="store.canEditStructure() ? 0 : null"
          [attr.aria-describedby]="store.canEditStructure() ? 'column-keys' : null"
          (keydown)="onHeaderKey($event)"
        >
          {{ column().title }}
        </h2>
        <span class="badge">{{ column().cards.length }}</span>
        @if (store.canEditStructure()) {
          <button
            type="button"
            class="icon-button"
            aria-label="Renommer la colonne"
            (click)="startRename()"
          >
            ✎
          </button>
          <button
            type="button"
            class="icon-button"
            aria-label="Supprimer la colonne"
            (click)="remove()"
          >
            🗑
          </button>
        }
      }
    </header>

    <ul
      cdkDropList
      [id]="'list-' + column().id"
      [cdkDropListData]="column()"
      (cdkDropListDropped)="dropped.emit($event)"
      [attr.aria-label]="'Cartes de ' + column().title"
    >
      @for (card of cards(); track card.id) {
        <li
          cdkDrag
          [cdkDragData]="card"
          [cdkDragDisabled]="!store.canEditCards()"
          [cdkDragStartDelay]="{ touch: 180, mouse: 0 }"
        >
          <button
            type="button"
            class="card"
            [id]="'card-' + card.id"
            [attr.aria-describedby]="store.canEditCards() ? 'card-keys' : null"
            (click)="opened.emit(card)"
            (keydown)="onCardKey($event, card)"
          >
            <app-card-tile [card]="card" [labels]="labels()" />
          </button>
        </li>
      }
    </ul>

    @if (store.canEditCards()) {
      @if (adding()) {
        <form (submit)="add($event)">
          <textarea
            #title
            rows="2"
            aria-label="Titre de la nouvelle carte"
            placeholder="Titre de la carte"
            maxlength="200"
            (keydown.enter)="add($event)"
            (keydown.escape)="adding.set(false)"
          ></textarea>
          <div class="row">
            <button type="submit" class="button primary small">Ajouter</button>
            <button type="button" class="button small" (click)="adding.set(false)">Annuler</button>
          </div>
        </form>
      } @else {
        <button type="button" class="add" (click)="startAdding()">+ Ajouter une carte</button>
      }
    }
  `,
  styles: `
    :host {
      display: flex;
      flex-direction: column;
      flex: 0 0 min(17.5rem, 82vw);
      max-height: 100%;
      padding: 0.5rem;
      border-radius: var(--radius);
      background: var(--surface-2);
    }
    header {
      display: flex;
      align-items: center;
      gap: 0.25rem;
      min-height: 2.5rem;
    }
    h2 {
      flex: 1;
      margin: 0;
      padding: 0 0.25rem;
      font-size: 0.95rem;
      overflow-wrap: anywhere;
    }
    ul {
      flex: 1;
      min-height: 2.5rem;
      margin: 0.25rem 0;
      padding: 0;
      overflow-y: auto;
      list-style: none;
    }
    li {
      margin-bottom: 0.4rem;
    }
    .card {
      display: block;
      width: 100%;
      padding: 0.6rem 0.7rem;
      border: 1px solid var(--border);
      border-radius: var(--radius);
      background: var(--surface);
      text-align: left;
      cursor: pointer;
    }
    .card:hover {
      border-color: var(--accent);
    }
    form {
      display: grid;
      gap: 0.4rem;
    }
    textarea {
      min-height: 0;
    }
    .add {
      padding: 0.45rem;
      border: 0;
      border-radius: var(--radius);
      background: none;
      color: var(--muted);
      text-align: left;
      cursor: pointer;
    }
    .add:hover {
      background: var(--surface);
      color: var(--text);
    }
    .cdk-drag-placeholder {
      opacity: 0.35;
    }
    .cdk-drag-animating,
    ul.cdk-drop-list-dragging li:not(.cdk-drag-placeholder) {
      transition: transform 0.2s ease;
    }
  `,
})
export class ColumnComponent {
  protected readonly store = inject(BoardStore);
  private readonly boards = inject(BoardService);
  private readonly cardService = inject(CardService);

  readonly column = input.required<Column>();
  readonly labels = input.required<Label[]>();
  /** The cards left by the filters. */
  readonly cards = input.required<CardSummary[]>();

  readonly opened = output<CardSummary>();
  readonly dropped = output<CdkDragDrop<Column, Column, CardSummary>>();
  readonly cardKey = output<CardKeyMove>();
  readonly moved = output<number>();

  protected readonly adding = signal(false);
  protected readonly renaming = signal(false);
  private readonly titleInput = viewChild<ElementRef<HTMLTextAreaElement>>('title');
  private readonly renameInput = viewChild<ElementRef<HTMLInputElement>>('rename');
  protected readonly count = computed(() => this.column().cards.length);

  protected startAdding(): void {
    this.adding.set(true);
    setTimeout(() => this.titleInput()?.nativeElement.focus());
  }

  /** Stays open afterwards, to type several cards in a row. */
  protected add(event: Event): void {
    event.preventDefault();
    const input = this.titleInput()?.nativeElement;
    const title = input?.value.trim();
    if (!input || !title) {
      return;
    }
    input.value = '';
    this.store.run(this.cardService.create(this.column().id, title));
  }

  protected startRename(): void {
    this.renaming.set(true);
    setTimeout(() => this.renameInput()?.nativeElement.select());
  }

  protected saveTitle(value: string): void {
    if (!this.renaming()) {
      return;
    }
    this.renaming.set(false);
    const title = value.trim();
    if (title && title !== this.column().title) {
      this.store.run(this.boards.renameList(this.column().id, title));
    }
  }

  protected remove(): void {
    const count = this.count();
    const warning = count ? ` et ses ${count} carte(s)` : '';
    if (confirm(`Supprimer la colonne « ${this.column().title} »${warning} ?`)) {
      this.store.run(this.boards.deleteList(this.column().id));
    }
  }

  protected onCardKey(event: KeyboardEvent, card: CardSummary): void {
    if (event.altKey && event.key.startsWith('Arrow')) {
      event.preventDefault();
      this.cardKey.emit({ card, key: event.key });
    }
  }

  protected onHeaderKey(event: KeyboardEvent): void {
    if (event.altKey && (event.key === 'ArrowLeft' || event.key === 'ArrowRight')) {
      event.preventDefault();
      this.moved.emit(event.key === 'ArrowLeft' ? -1 : 1);
    }
  }
}
