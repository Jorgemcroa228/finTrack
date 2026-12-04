import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { API, sessionToken } from '../../../testing/test-helpers';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';

describe('authInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let auth: AuthService;
  let navigate: ReturnType<typeof vi.spyOn>;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
    navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
  });

  afterEach(() => httpMock.verify());

  it('adds the Bearer header to API requests', () => {
    const token = sessionToken();
    auth.setToken(token);

    http.get(`${API}/wallets`).subscribe();

    expect(httpMock.expectOne(`${API}/wallets`).request.headers.get('Authorization')).toBe(`Bearer ${token}`);
  });

  it('does not add the header without a session or outside the API', () => {
    http.get(`${API}/wallets`).subscribe();
    expect(httpMock.expectOne(`${API}/wallets`).request.headers.has('Authorization')).toBe(false);

    auth.setToken(sessionToken());
    http.get('https://example.com/data').subscribe();
    expect(httpMock.expectOne('https://example.com/data').request.headers.has('Authorization')).toBe(false);
  });

  it('a 401 from the API logs out and goes to /login', () => {
    auth.setToken(sessionToken());

    http.get(`${API}/wallets`).subscribe({ error: () => undefined });
    httpMock.expectOne(`${API}/wallets`).flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(auth.isLoggedIn()).toBe(false);
    expect(navigate).toHaveBeenCalledWith('/login');
  });

  it('a 401 from /auth (wrong credentials) does not log out or redirect', () => {
    auth.setToken(sessionToken());

    http.post(`${API}/auth/login`, {}).subscribe({ error: () => undefined });
    httpMock.expectOne(`${API}/auth/login`).flush({ error: 'x' }, { status: 401, statusText: 'Unauthorized' });

    expect(auth.isLoggedIn()).toBe(true);
    expect(navigate).not.toHaveBeenCalled();
  });
});
