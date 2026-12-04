import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { API, makeToken, sessionToken } from '../../../testing/test-helpers';
import { AuthService, TOKEN_KEY, decodeSession } from './auth.service';

describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('login stores the token and exposes the current user', () => {
    const token = sessionToken('ADMIN', 'Ana');
    service.login('ana@mail.com', 'password1').subscribe();

    const req = http.expectOne(`${API}/auth/login`);
    expect(req.request.body).toEqual({ email: 'ana@mail.com', password: 'password1' });
    req.flush({ token, user: { id: 1, name: 'Ana', email: 'ana@mail.com', role: 'ADMIN' } });

    expect(localStorage.getItem(TOKEN_KEY)).toBe(token);
    expect(service.currentUser()).toEqual({ id: 1, name: 'Ana', role: 'ADMIN' });
    expect(service.isAdmin()).toBe(true);
  });

  it('register stores the token', () => {
    service.register('Ana', 'ana@mail.com', 'password1').subscribe();

    const req = http.expectOne(`${API}/auth/register`);
    expect(req.request.body).toEqual({ name: 'Ana', email: 'ana@mail.com', password: 'password1' });
    req.flush({ token: sessionToken(), user: { id: 1, name: 'Ana', email: 'ana@mail.com', role: 'USER' } });

    expect(service.isLoggedIn()).toBe(true);
  });

  it('logout removes the token', () => {
    service.setToken(sessionToken());
    service.logout();

    expect(localStorage.getItem(TOKEN_KEY)).toBeNull();
    expect(service.isLoggedIn()).toBe(false);
  });

  it('an expired token is not a session', () => {
    service.setToken(sessionToken('USER', 'Ana', -1));

    expect(service.isLoggedIn()).toBe(false);
    expect(service.getToken()).toBeNull();
    expect(localStorage.getItem(TOKEN_KEY)).toBeNull();
  });

  it('decodeSession reads UTF-8 names and rejects malformed tokens', () => {
    const token = makeToken({ sub: '3', name: 'José Peña', role: 'USER', exp: Date.now() / 1000 + 60 });

    expect(decodeSession(token)?.name).toBe('José Peña');
    expect(decodeSession('not-a-token')).toBeNull();
    expect(decodeSession(null)).toBeNull();
  });
});
