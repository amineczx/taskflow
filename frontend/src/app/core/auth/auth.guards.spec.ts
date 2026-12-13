import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  RouterStateSnapshot,
  UrlTree,
  provideRouter,
} from '@angular/router';
import { signIn } from '../../../testing/fixtures';
import { authGuard, guestGuard } from './auth.guards';

describe('guards', () => {
  const route = {} as ActivatedRouteSnapshot;
  const state = { url: '/tableaux/3' } as RouterStateSnapshot;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient()] });
  });

  const run = (guard: typeof authGuard) => TestBed.runInInjectionContext(() => guard(route, state));

  it('redirects a visitor to the sign in page, remembering where they were going', () => {
    const result = run(authGuard) as UrlTree;

    expect(result.toString()).toBe('/connexion?retour=%2Ftableaux%2F3');
    expect(run(guestGuard)).toBe(true);
  });

  it('lets a signed in user through and keeps them off the sign in page', () => {
    signIn();

    expect(run(authGuard)).toBe(true);
    expect((run(guestGuard) as UrlTree).toString()).toBe('/');
  });
});
