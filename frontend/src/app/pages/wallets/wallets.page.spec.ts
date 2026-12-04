import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { API, clickButton, submitForm, typeInto } from '../../../testing/test-helpers';
import { WalletsPage } from './wallets.page';

describe('WalletsPage', () => {
  let fixture: ComponentFixture<WalletsPage>;
  let el: HTMLElement;
  let http: HttpTestingController;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      imports: [WalletsPage],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(WalletsPage);
    el = fixture.nativeElement;
    http.expectOne(`${API}/wallets`).flush([{ id: 1, name: 'Ahorros' }]);
    await fixture.whenStable();
  });

  afterEach(() => http.verify());

  const walletNames = () => Array.from(el.querySelectorAll('.wallet-name')).map((n) => n.textContent?.trim());

  it('lists the wallets without balance', () => {
    expect(walletNames()).toEqual(['Ahorros']);
    expect(el.querySelector('.balance')).toBeNull();
  });

  it('creates a wallet and adds it to the list', async () => {
    typeInto(el, '#wallet-name', 'Casa');
    typeInto(el, '#wallet-password', 'walletpass');
    submitForm(el, 'section:last-of-type form');

    const req = http.expectOne(`${API}/wallets`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ name: 'Casa', password: 'walletpass' });
    req.flush({ id: 2, name: 'Casa' }, { status: 201, statusText: 'Created' });
    await fixture.whenStable();

    expect(walletNames()).toEqual(['Ahorros', 'Casa']);
  });

  it('opens a wallet with its password and shows the balance', async () => {
    clickButton(el, 'Ver saldo');
    await fixture.whenStable();
    typeInto(el, '#unlock-1', 'walletpass');
    submitForm(el, 'form.unlock');

    const req = http.expectOne(`${API}/wallets/1/unlock`);
    expect(req.request.body).toEqual({ password: 'walletpass' });
    req.flush({ id: 1, name: 'Ahorros', balance: 0 });
    await fixture.whenStable();

    expect(el.querySelector('.balance')?.textContent).toContain('0.00');
  });

  it('shows the error for a wrong wallet password', async () => {
    clickButton(el, 'Ver saldo');
    await fixture.whenStable();
    typeInto(el, '#unlock-1', 'wrong-pass');
    submitForm(el, 'form.unlock');

    http
      .expectOne(`${API}/wallets/1/unlock`)
      .flush({ error: 'Contraseña de la billetera incorrecta' }, { status: 403, statusText: 'Forbidden' });
    await fixture.whenStable();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('Contraseña de la billetera incorrecta');
    expect(el.querySelector('.balance')).toBeNull();
  });
});
