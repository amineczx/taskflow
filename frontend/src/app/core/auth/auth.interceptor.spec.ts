import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { authResponse, settle, signIn } from '../../../testing/fixtures';
import { authInterceptor } from './auth.interceptor';

const UNAUTHORIZED = { status: 401, statusText: 'Unauthorized' };

describe('authInterceptor', () => {
  let client: HttpClient;
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    signIn();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    client = TestBed.inject(HttpClient);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('adds the access token to API calls', () => {
    client.get('/api/workspaces').subscribe();

    const request = http.expectOne('/api/workspaces').request;
    expect(request.headers.get('Authorization')).toBe('Bearer access-1');
  });

  it('sends no token with the calls that open a session', () => {
    client.post('/api/auth/login', {}).subscribe();

    expect(http.expectOne('/api/auth/login').request.headers.has('Authorization')).toBe(false);
  });

  it('refreshes once for several failing requests and replays them', async () => {
    const results: unknown[] = [];
    client.get('/api/workspaces').subscribe((body) => results.push(body));
    client.get('/api/notifications').subscribe((body) => results.push(body));

    http.expectOne('/api/workspaces').flush(null, UNAUTHORIZED);
    http.expectOne('/api/notifications').flush(null, UNAUTHORIZED);
    await settle();
    http.expectOne('/api/auth/refresh').flush(authResponse('2'));
    await settle();

    for (const url of ['/api/workspaces', '/api/notifications']) {
      const retry = http.expectOne(url);
      expect(retry.request.headers.get('Authorization')).toBe('Bearer access-2');
      retry.flush({ url });
    }
    expect(results).toHaveLength(2);
  });

  it('sends the user to the sign in page when the session cannot be renewed', async () => {
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    let status = 0;
    client.get('/api/workspaces').subscribe({ error: (error) => (status = error.status) });

    http.expectOne('/api/workspaces').flush(null, UNAUTHORIZED);
    await settle();
    http.expectOne('/api/auth/refresh').flush(null, UNAUTHORIZED);
    await settle();

    expect(status).toBe(401);
    expect(navigate).toHaveBeenCalledWith(['/connexion'], expect.anything());
  });

  it('leaves the other errors to the caller', () => {
    let status = 0;
    client.get('/api/boards/1').subscribe({ error: (error) => (status = error.status) });

    http.expectOne('/api/boards/1').flush(null, { status: 403, statusText: 'Forbidden' });

    expect(status).toBe(403);
  });
});
