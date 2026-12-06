import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { API, sessionToken, submitForm, typeInto } from '../../../testing/test-helpers';
import { AuthService } from '../../core/auth/auth.service';
import { AUTH_BG_CLASS } from '../../shared/auth-background';
import { LoginPage } from './login.page';

describe('LoginPage', () => {
  let fixture: ComponentFixture<LoginPage>;
  let el: HTMLElement;
  let http: HttpTestingController;
  let navigate: ReturnType<typeof vi.spyOn>;

  beforeEach(async () => {
    localStorage.clear();
    TestBed.configureTestingModule({
      imports: [LoginPage],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    fixture = TestBed.createComponent(LoginPage);
    el = fixture.nativeElement;
    await fixture.whenStable();
  });

  afterEach(() => http.verify());

  it('shows field errors and does not call the API when the form is invalid', async () => {
    submitForm(el);
    await fixture.whenStable();

    expect(el.textContent).toContain('Introduce un correo válido.');
    expect(el.textContent).toContain('Introduce tu contraseña.');
    http.expectNone(`${API}/auth/login`);
  });

  it('logs in and goes to /wallets', async () => {
    typeInto(el, '#login-email', 'ana@mail.com');
    typeInto(el, '#login-password', 'password1');
    submitForm(el);

    const req = http.expectOne(`${API}/auth/login`);
    expect(req.request.body).toEqual({ email: 'ana@mail.com', password: 'password1' });
    req.flush({ token: sessionToken(), user: { id: 1, name: 'Ana', email: 'ana@mail.com', role: 'USER' } });
    await fixture.whenStable();

    expect(TestBed.inject(AuthService).isLoggedIn()).toBe(true);
    expect(navigate).toHaveBeenCalledWith('/wallets');
  });

  it('shows "Correo o contraseña incorrectos" from the backend', async () => {
    typeInto(el, '#login-email', 'ana@mail.com');
    typeInto(el, '#login-password', 'wrong-pass');
    submitForm(el);

    http
      .expectOne(`${API}/auth/login`)
      .flush({ error: 'Correo o contraseña incorrectos' }, { status: 401, statusText: 'Unauthorized' });
    await fixture.whenStable();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('Correo o contraseña incorrectos');
    expect(navigate).not.toHaveBeenCalled();
  });

  it('uses the blue liquid glass box and the wave fill button (spec 006)', () => {
    expect(el.querySelector('form')?.classList).toContain('liquid-glass');
    expect(el.querySelector('button[type="submit"]')?.classList).toContain('wave-fill-btn');
  });

  it('shows the network background on <body> only while the page is open', () => {
    expect(document.body.classList).toContain(AUTH_BG_CLASS);

    fixture.destroy();
    expect(document.body.classList).not.toContain(AUTH_BG_CLASS);
  });
});
