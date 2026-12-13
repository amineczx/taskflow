import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { authResponse, settle, signIn } from '../../../testing/fixtures';
import { AuthService } from './auth.service';

describe('AuthService', () => {
  let http: HttpTestingController;

  function create(): AuthService {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    return TestBed.inject(AuthService);
  }

  beforeEach(() => localStorage.clear());
  afterEach(() => http.verify());

  it('keeps the session after a sign in, across reloads', () => {
    const auth = create();

    auth.login('demo@taskflow.dev', 'demo1234').subscribe();
    http.expectOne('/api/auth/login').flush(authResponse());

    expect(auth.isAuthenticated()).toBe(true);
    expect(auth.accessToken()).toBe('access-1');
    expect(localStorage.getItem('taskflow.session')).toContain('refresh-1');
  });

  it('revokes the refresh token on sign out and forgets the session at once', () => {
    signIn();
    const auth = create();

    auth.logout().subscribe();

    expect(auth.isAuthenticated()).toBe(false);
    const request = http.expectOne('/api/auth/logout');
    expect(request.request.body).toEqual({ refreshToken: 'refresh-1' });
    request.flush(null);
  });

  it('shares one refresh between simultaneous callers', async () => {
    signIn();
    const auth = create();
    const tokens: string[] = [];

    auth.refresh('access-1').subscribe((token) => tokens.push(token));
    auth.refresh('access-1').subscribe((token) => tokens.push(token));
    await settle();
    http.expectOne('/api/auth/refresh').flush(authResponse('2'));
    await settle();

    expect(tokens).toEqual(['access-2', 'access-2']);
  });

  it('reuses the tokens another tab has just obtained', async () => {
    signIn();
    const auth = create();
    signIn('9');
    let received = '';

    auth.refresh('access-1').subscribe((token) => (received = token));
    await settle();

    http.expectNone('/api/auth/refresh');
    expect(received).toBe('access-9');
  });

  it('drops the session when the refresh token is refused', async () => {
    signIn();
    const auth = create();
    let failed = false;

    auth.refresh('access-1').subscribe({ error: () => (failed = true) });
    await settle();
    http.expectOne('/api/auth/refresh').flush(null, { status: 401, statusText: 'Unauthorized' });
    await settle();

    expect(failed).toBe(true);
    expect(auth.isAuthenticated()).toBe(false);
  });

  it('keeps the session when the server is merely unreachable', async () => {
    signIn();
    const auth = create();

    auth.refresh('access-1').subscribe({ error: () => undefined });
    await settle();
    http.expectOne('/api/auth/refresh').flush(null, { status: 503, statusText: 'Unavailable' });
    await settle();

    expect(auth.isAuthenticated()).toBe(true);
  });
});
