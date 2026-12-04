import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';

import { sessionToken } from '../../../testing/test-helpers';
import { adminGuard } from './admin.guard';
import { AuthService } from './auth.service';

describe('adminGuard', () => {
  const run = () =>
    TestBed.runInInjectionContext(() => adminGuard({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot));

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
  });

  it('sends a USER to /', () => {
    TestBed.inject(AuthService).setToken(sessionToken('USER'));

    expect(TestBed.inject(Router).serializeUrl(run() as UrlTree)).toBe('/');
  });

  it('lets an ADMIN through', () => {
    TestBed.inject(AuthService).setToken(sessionToken('ADMIN'));

    expect(run()).toBe(true);
  });
});
