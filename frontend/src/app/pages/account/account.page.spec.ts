import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { API, sessionToken, submitForm, typeInto } from '../../../testing/test-helpers';
import { AuthService } from '../../core/auth/auth.service';
import { AccountPage } from './account.page';

describe('AccountPage', () => {
  const ana = { id: 1, name: 'Ana', email: 'ana@mail.com', role: 'USER' };
  let fixture: ComponentFixture<AccountPage>;
  let el: HTMLElement;
  let http: HttpTestingController;
  let auth: AuthService;
  let navigate: ReturnType<typeof vi.spyOn>;

  beforeEach(async () => {
    localStorage.clear();
    TestBed.configureTestingModule({
      imports: [AccountPage],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
    auth.setToken(sessionToken('USER', 'Ana'));
    navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    fixture = TestBed.createComponent(AccountPage);
    el = fixture.nativeElement;
    http.expectOne(`${API}/users/me`).flush(ana);
    await fixture.whenStable();
  });

  afterEach(() => {
    http.verify();
    vi.restoreAllMocks();
  });

  it('shows the account data in the form', () => {
    expect(el.querySelector('[data-testid="account-summary"]')?.textContent).toContain('ana@mail.com');
    expect((el.querySelector('#account-name') as HTMLInputElement).value).toBe('Ana');
  });

  it('leaves room at the top for the navbar (spec 009)', () => {
    expect(el.querySelector('main.page')!.classList).toContain('has-navbar');
  });

  it('updates the account and the session name', async () => {
    typeInto(el, '#account-name', 'Ana B');
    typeInto(el, '#account-current-password', 'password1');
    submitForm(el, 'section:first-of-type form');

    const req = http.expectOne(`${API}/users/me`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({ name: 'Ana B', email: 'ana@mail.com', currentPassword: 'password1' });
    req.flush({ token: sessionToken('USER', 'Ana B'), user: { ...ana, name: 'Ana B' } });
    await fixture.whenStable();

    expect(el.textContent).toContain('Datos actualizados.');
    expect(auth.currentUser()?.name).toBe('Ana B');
  });

  it('shows the error when the current password is wrong', async () => {
    typeInto(el, '#account-current-password', 'wrong-pass');
    submitForm(el, 'section:first-of-type form');

    http
      .expectOne(`${API}/users/me`)
      .flush({ error: 'La contraseña actual no es correcta' }, { status: 403, statusText: 'Forbidden' });
    await fixture.whenStable();

    expect(el.textContent).toContain('La contraseña actual no es correcta');
  });

  it('deletes the account after confirming, logs out and goes home', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    typeInto(el, '#delete-current-password', 'password1');
    submitForm(el, 'section:last-of-type form');

    const req = http.expectOne(`${API}/users/me`);
    expect(req.request.method).toBe('DELETE');
    expect(req.request.body).toEqual({ currentPassword: 'password1' });
    req.flush(null, { status: 204, statusText: 'No Content' });
    await fixture.whenStable();

    expect(auth.isLoggedIn()).toBe(false);
    expect(navigate).toHaveBeenCalledWith('/');
  });

  it('does not delete when the confirmation is cancelled', () => {
    vi.spyOn(window, 'confirm').mockReturnValue(false);
    typeInto(el, '#delete-current-password', 'password1');
    submitForm(el, 'section:last-of-type form');

    http.expectNone(`${API}/users/me`);
    expect(auth.isLoggedIn()).toBe(true);
  });
});
