import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Subject } from 'rxjs';
import { boardDetail } from '../../../testing/fixtures';
import { BoardMessage } from '../../core/models';
import { RealtimeService } from '../../core/realtime/realtime.service';
import { BoardStore } from './board.store';

describe('BoardStore', () => {
  let http: HttpTestingController;
  let store: BoardStore;
  let events: Subject<unknown>;

  beforeEach(() => {
    vi.useFakeTimers();
    events = new Subject();
    TestBed.configureTestingModule({
      providers: [
        BoardStore,
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: RealtimeService,
          useValue: {
            watch: (destination: string) =>
              destination.endsWith('/presence') ? new Subject() : events,
            reconnections: () => new Subject<void>(),
          },
        },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    store = TestBed.inject(BoardStore);
    store.open(5);
    http.expectOne('/api/boards/5').flush(boardDetail());
  });

  afterEach(() => {
    vi.useRealTimers();
    http.verify();
  });

  const ids = () => store.board()!.lists.map((list) => list.cards.map((card) => card.id));

  it('shows a moved card at once, then what the server holds', () => {
    store.moveCard(2, 2, null);

    expect(ids()).toEqual([
      [1, 3],
      [2, 4],
    ]);
    const move = http.expectOne('/api/cards/2/position');
    expect(move.request.body).toEqual({ listId: 2, afterCardId: null });
    move.flush({});
    vi.advanceTimersByTime(200);
    http.expectOne('/api/boards/5').flush(boardDetail());
  });

  it('puts the card back when the move is refused', () => {
    store.moveCard(2, 2, null);

    http
      .expectOne('/api/cards/2/position')
      .flush({ detail: 'Refusé' }, { status: 409, statusText: 'Conflict' });
    vi.advanceTimersByTime(200);
    http.expectOne('/api/boards/5').flush(boardDetail());

    expect(ids()).toEqual([[1, 2, 3], [4]]);
  });

  it('reloads once for a burst of events from others', () => {
    const message: BoardMessage = { type: 'CARD_CREATED', boardId: 5, actorId: 2, payload: {} };

    events.next(message);
    events.next(message);
    events.next(message);
    vi.advanceTimersByTime(200);

    http.expectOne('/api/boards/5').flush(boardDetail());
  });

  it('gives up the board when the access is lost', () => {
    store.reload();
    vi.advanceTimersByTime(200);
    http
      .expectOne('/api/boards/5')
      .flush({ detail: 'Ressource introuvable' }, { status: 404, statusText: 'Not Found' });

    expect(store.board()).toBeNull();
    expect(store.error()).toBe('Ressource introuvable');
  });

  it('lets a viewer change nothing', () => {
    store.board.set(boardDetail({ role: 'VIEWER' }));

    expect(store.canEditCards()).toBe(false);
    expect(store.canEditStructure()).toBe(false);
  });
});
