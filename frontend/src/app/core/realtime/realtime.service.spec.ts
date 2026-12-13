import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { RxStomp, RxStompState } from '@stomp/rx-stomp';
import { BehaviorSubject, Subject } from 'rxjs';
import { signIn } from '../../../testing/fixtures';
import { AuthService } from '../auth/auth.service';
import { RealtimeService, STOMP_CLIENT, isExpiring } from './realtime.service';

describe('RealtimeService', () => {
  const messages = new Subject<{ body: string }>();
  const state = new BehaviorSubject(RxStompState.CONNECTING);
  const client = {
    configure: vi.fn(),
    activate: vi.fn(),
    deactivate: vi.fn(() => Promise.resolve()),
    watch: vi.fn(() => messages),
    connectionState$: state,
    connected$: state,
  };

  beforeEach(() => {
    localStorage.clear();
    signIn();
    vi.clearAllMocks();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        { provide: STOMP_CLIENT, useValue: () => client as unknown as RxStomp },
      ],
    });
  });

  it('connects once and parses the messages', () => {
    const realtime = TestBed.inject(RealtimeService);
    const received: unknown[] = [];

    realtime.watch('/topic/boards/1').subscribe((message) => received.push(message));
    realtime.watch('/topic/boards/1/presence').subscribe();
    messages.next({ body: '{"type":"CARD_CREATED"}' });

    expect(client.activate).toHaveBeenCalledTimes(1);
    expect(received).toEqual([{ type: 'CARD_CREATED' }]);
  });

  it('closes the connection when the session ends', () => {
    const realtime = TestBed.inject(RealtimeService);
    realtime.watch('/topic/boards/1').subscribe();
    TestBed.tick();

    TestBed.inject(AuthService).clear();
    TestBed.tick();

    expect(client.deactivate).toHaveBeenCalled();
  });

  it('knows when a token is about to expire', () => {
    const token = (exp: number) => `x.${btoa(JSON.stringify({ exp }))}.y`;

    expect(isExpiring(token(1000), 990_000)).toBe(true);
    expect(isExpiring(token(1000), 100_000)).toBe(false);
  });
});
