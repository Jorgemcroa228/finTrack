import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';

import { API, sessionToken, submitForm, typeInto } from '../../../testing/test-helpers';
import { AuthService } from '../../core/auth/auth.service';
import { AUTH_BG_CLASS } from '../../shared/auth-background';
import { SignupPage } from './signup.page';

describe('SignupPage', () => {
  let fixture: ComponentFixture<SignupPage>;
  let el: HTMLElement;
  let http: HttpTestingController;
  let navigate: ReturnType<typeof vi.spyOn>;

  beforeEach(async () => {
    localStorage.clear();
    TestBed.configureTestingModule({
      imports: [SignupPage],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    fixture = TestBed.createComponent(SignupPage);
    el = fixture.nativeElement;
    await fixture.whenStable();
  });

  afterEach(() => http.verify());

  it('rejects a password shorter than 8 characters', async () => {
    typeInto(el, '#signup-name', 'Ana');
    typeInto(el, '#signup-email', 'ana@mail.com');
    typeInto(el, '#signup-password', 'short');
    submitForm(el);
    await fixture.whenStable();

    expect(el.textContent).toContain('La contraseña debe tener al menos 8 caracteres.');
    http.expectNone(`${API}/auth/register`);
  });

  it('creates the account, starts the session and goes to /wallets', async () => {
    typeInto(el, '#signup-name', ' Ana ');
    typeInto(el, '#signup-email', 'ana@mail.com');
    typeInto(el, '#signup-password', 'password1');
    submitForm(el);

    const req = http.expectOne(`${API}/auth/register`);
    expect(req.request.body).toEqual({ name: 'Ana', email: 'ana@mail.com', password: 'password1' });
    req.flush(
      { token: sessionToken(), user: { id: 1, name: 'Ana', email: 'ana@mail.com', role: 'USER' } },
      { status: 201, statusText: 'Created' },
    );
    await fixture.whenStable();

    expect(TestBed.inject(AuthService).isLoggedIn()).toBe(true);
    expect(navigate).toHaveBeenCalledWith('/wallets');
  });

  it('shows the 409 error for a repeated email', async () => {
    typeInto(el, '#signup-name', 'Ana');
    typeInto(el, '#signup-email', 'ana@mail.com');
    typeInto(el, '#signup-password', 'password1');
    submitForm(el);

    http
      .expectOne(`${API}/auth/register`)
      .flush({ error: 'El correo ya está registrado' }, { status: 409, statusText: 'Conflict' });
    await fixture.whenStable();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('El correo ya está registrado');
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
