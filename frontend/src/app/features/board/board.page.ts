import { LiveAnnouncer } from '@angular/cdk/a11y';
import { CdkDrag, CdkDragDrop, CdkDropList, CdkDropListGroup } from '@angular/cdk/drag-drop';
import {
  Component,
  computed,
  effect,
  inject,
  input,
  numberAttribute,
  signal,
  untracked,
} from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { BoardService } from '../../core/api/board.service';
import { CardSummary, Column } from '../../core/models';
import { RealtimeService } from '../../core/realtime/realtime.service';
import { AvatarComponent } from '../../shared/components/avatar.component';
import { CardFilter, NO_FILTER, afterCardId, matches } from './board-logic';
import { BoardStore } from './board.store';
import { BoardActivityComponent } from './board-activity.component';
import { BoardSettingsComponent } from './board-settings.component';
import { CardDialogComponent } from './card-dialog.component';
import { CardSearchComponent } from './card-search.component';
import { CardKeyMove, ColumnComponent } from './column.component';
import { FilterBarComponent } from './filter-bar.component';

@Component({
  selector: 'app-board-page',
  imports: [
    RouterLink,
    CdkDropListGroup,
    CdkDropList,
    CdkDrag,
    AvatarComponent,
    ColumnComponent,
    FilterBarComponent,
    CardDialogComponent,
    CardSearchComponent,
    BoardSettingsComponent,
    BoardActivityComponent,
  ],
  providers: [BoardStore],
  templateUrl: './board.page.html',
  styleUrl: './board.page.scss',
})
export class BoardPage {
  protected readonly store = inject(BoardStore);
  protected readonly realtime = inject(RealtimeService);
  private readonly boards = inject(BoardService);
  private readonly router = inject(Router);
  private readonly announcer = inject(LiveAnnouncer);

  readonly boardId = input.required({ transform: numberAttribute });
  /** Query parameter: the card to show. */
  readonly carte = input<string>();

  protected readonly filter = signal<CardFilter>(NO_FILTER);
  protected readonly panel = signal<'search' | 'settings' | 'activity' | null>(null);
  protected readonly addingList = signal(false);
  protected readonly openCardId = computed(() => Number(this.carte()) || null);

  protected readonly visible = computed(() => {
    const filter = this.filter();
    return new Map(
      (this.store.board()?.lists ?? []).map((list) => [
        list.id,
        list.cards.filter((card) => matches(card, filter)),
      ]),
    );
  });

  constructor() {
    effect(() => {
      const boardId = this.boardId();
      untracked(() => {
        this.filter.set(NO_FILTER);
        this.panel.set(null);
        this.store.open(boardId);
      });
    });
  }

  protected openCard(cardId: number | null): void {
    void this.router.navigate([], { queryParams: { carte: cardId }, queryParamsHandling: 'merge' });
  }

  protected closeCard(): void {
    const id = this.openCardId();
    this.openCard(null);
    // back to where the keyboard was
    setTimeout(() => document.getElementById(`card-${id}`)?.focus());
  }

  protected dropCard(event: CdkDragDrop<Column, Column, CardSummary>): void {
    const card = event.item.data;
    const target = event.container.data;
    if (event.previousContainer === event.container && event.previousIndex === event.currentIndex) {
      return;
    }
    const after = afterCardId(
      target.cards,
      this.visible().get(target.id) ?? [],
      card.id,
      event.currentIndex,
    );
    this.store.moveCard(card.id, target.id, after);
  }

  /** The keyboard counterpart of dragging: Alt and an arrow. */
  protected moveWithKey({ card, key }: CardKeyMove): void {
    const lists = this.store.board()?.lists ?? [];
    const listIndex = lists.findIndex((list) => list.id === card.listId);
    if (!this.store.canEditCards() || listIndex < 0) {
      return;
    }
    let target = lists[listIndex];
    let index = (this.visible().get(target.id) ?? []).findIndex((other) => other.id === card.id);
    if (key === 'ArrowUp' || key === 'ArrowDown') {
      index += key === 'ArrowUp' ? -1 : 1;
      if (index < 0 || index >= (this.visible().get(target.id)?.length ?? 0)) {
        return;
      }
    } else {
      const next = lists[listIndex + (key === 'ArrowLeft' ? -1 : 1)];
      if (!next) {
        return;
      }
      target = next;
      index = Math.min(index, this.visible().get(target.id)?.length ?? 0);
    }
    const after = afterCardId(target.cards, this.visible().get(target.id) ?? [], card.id, index);
    this.store.moveCard(card.id, target.id, after);
    void this.announcer.announce(
      `Carte « ${card.title} » déplacée dans ${target.title}, position ${index + 1}`,
    );
    setTimeout(() => document.getElementById(`card-${card.id}`)?.focus(), 50);
  }

  protected dropList(event: CdkDragDrop<Column[]>): void {
    if (event.previousIndex !== event.currentIndex) {
      this.store.moveList((event.item.data as Column).id, event.currentIndex);
    }
  }

  protected shiftList(column: Column, offset: number): void {
    const lists = this.store.board()?.lists ?? [];
    const index = lists.findIndex((list) => list.id === column.id) + offset;
    if (index >= 0 && index < lists.length) {
      this.store.moveList(column.id, index);
      void this.announcer.announce(`Colonne « ${column.title} » en position ${index + 1}`);
    }
  }

  protected addList(event: Event, input: HTMLInputElement): void {
    event.preventDefault();
    const title = input.value.trim();
    if (title) {
      input.value = '';
      this.store.run(this.boards.createList(this.boardId(), title));
    }
  }
}
