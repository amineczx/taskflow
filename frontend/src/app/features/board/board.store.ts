import { DestroyRef, Injectable, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  Observable,
  Subject,
  Subscription,
  debounceTime,
  switchMap,
  catchError,
  EMPTY,
} from 'rxjs';
import { BoardService } from '../../core/api/board.service';
import { CardService } from '../../core/api/card.service';
import { toProblem } from '../../core/errors/problem';
import { BoardDetail, BoardMessage, UserSummary } from '../../core/models';
import { RealtimeService } from '../../core/realtime/realtime.service';
import { ToastService } from '../../core/toast/toast.service';
import { atLeast } from '../../shared/util/labels';
import { withCardMoved } from './board-logic';

/** The state of the board on screen. One instance per board page. */
@Injectable()
export class BoardStore {
  private readonly boards = inject(BoardService);
  private readonly cards = inject(CardService);
  private readonly realtime = inject(RealtimeService);
  private readonly toasts = inject(ToastService);
  private readonly destroyRef = inject(DestroyRef);

  private boardId = 0;
  private live = new Subscription();
  private readonly reloads = new Subject<void>();
  private readonly messages = new Subject<BoardMessage>();

  readonly board = signal<BoardDetail | null>(null);
  /** Set when the board cannot be shown at all. */
  readonly error = signal('');
  readonly present = signal<UserSummary[]>([]);
  /** What others (or this user) just changed. */
  readonly changes: Observable<BoardMessage> = this.messages.asObservable();

  private readonly writable = computed(() => this.board()?.board.archived === false);
  readonly canEditCards = computed(() => this.writable() && atLeast(this.board()?.role, 'MEMBER'));
  readonly canEditStructure = computed(
    () => this.writable() && atLeast(this.board()?.role, 'ADMIN'),
  );
  readonly isAdmin = computed(() => atLeast(this.board()?.role, 'ADMIN'));

  constructor() {
    // a burst of events (or of our own writes) costs a single request
    this.reloads
      .pipe(
        debounceTime(120),
        switchMap(() =>
          this.boards.get(this.boardId).pipe(
            catchError((error: unknown) => {
              this.fail(error);
              return EMPTY;
            }),
          ),
        ),
        takeUntilDestroyed(),
      )
      .subscribe((board) => this.board.set(board));
    this.destroyRef.onDestroy(() => this.live.unsubscribe());
  }

  open(boardId: number): void {
    this.boardId = boardId;
    this.live.unsubscribe();
    this.board.set(null);
    this.error.set('');
    this.present.set([]);
    this.boards.get(boardId).subscribe({
      next: (board) => {
        this.board.set(board);
        this.listen();
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  reload(): void {
    this.reloads.next();
  }

  moveCard(cardId: number, targetListId: number, after: number | null): void {
    this.board.update((board) =>
      board ? { ...board, lists: withCardMoved(board.lists, cardId, targetListId, after) } : board,
    );
    this.run(this.cards.move(cardId, targetListId, after));
  }

  moveList(listId: number, index: number): void {
    const board = this.board();
    const moved = board?.lists.find((list) => list.id === listId);
    if (!board || !moved) {
      return;
    }
    const others = board.lists.filter((list) => list.id !== listId);
    const after = index > 0 ? others[index - 1].id : null;
    this.board.set({ ...board, lists: others.toSpliced(index, 0, moved) });
    this.run(this.boards.moveList(listId, after));
  }

  /** Runs a change, then shows what the server now holds, whether it was accepted or not. */
  run(request: Observable<unknown>, done?: () => void): void {
    request.subscribe({
      next: () => {
        done?.();
        this.reload();
      },
      error: (error: unknown) => {
        this.toasts.failure(error);
        this.reload();
      },
    });
  }

  private listen(): void {
    const topic = `/topic/boards/${this.boardId}`;
    this.live = this.realtime.watch<BoardMessage>(topic).subscribe((message) => {
      if (message.type === 'BOARD_DELETED') {
        this.board.set(null);
        this.error.set('Ce tableau a été supprimé');
        this.live.unsubscribe();
        return;
      }
      this.messages.next(message);
      this.reload();
    });
    // subscribed after the board itself: being listed means events are being received
    this.live.add(
      this.realtime
        .watch<UserSummary[]>(`${topic}/presence`)
        .subscribe((present) => this.present.set(present)),
    );
    this.live.add(this.realtime.reconnections().subscribe(() => this.reload()));
  }

  private fail(error: unknown): void {
    const problem = toProblem(error);
    // a passing network failure keeps what is on screen
    if (this.board() && problem.status !== 403 && problem.status !== 404) {
      this.toasts.error(problem.message);
      return;
    }
    this.board.set(null);
    this.error.set(problem.message);
    this.live.unsubscribe();
  }
}
