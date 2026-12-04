import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';

import { sessionToken } from '../../../testing/test-helpers';
import { authGuard, guestGuard } from './auth.guard';
import { AuthService } from './auth.service';

describe('authGuard and guestGuard', () => {
  const route = {} as ActivatedRouteSnapshot;
  const state = {} as RouterStateSnapshot;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
  });

  const run = (guard: typeof authGuard) => TestBed.runInInjectionContext(() => guard(route, state));
  const url = (result: unknown) => TestBed.inject(Router).serializeUrl(result as UrlTree);

  it('authGuard redirects to /login without a session', () => {
    expect(url(run(authGuard))).toBe('/login');
  });

  it('authGuard lets a logged-in user through', () => {
    TestBed.inject(AuthService).setToken(sessionToken());

    expect(run(authGuard)).toBe(true);
  });

  it('authGuard treats an expired token as no session', () => {
    TestBed.inject(AuthService).setToken(sessionToken('USER', 'Ana', -5));

    expect(url(run(authGuard))).toBe('/login');
  });

  it('guestGuard sends a logged-in user to /wallets', () => {
    TestBed.inject(AuthService).setToken(sessionToken());

    expect(url(run(guestGuard))).toBe('/wallets');
  });

  it('guestGuard lets a visitor through', () => {
    expect(run(guestGuard)).toBe(true);
  });
});
