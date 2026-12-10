import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { API, clickButton, submitForm, typeInto } from '../../../testing/test-helpers';
import { Transaction } from '../../core/finance/finance.models';
import { WalletDetail } from '../../core/wallet.service';
import { WalletsPage } from './wallets.page';

describe('WalletsPage', () => {
  let fixture: ComponentFixture<WalletsPage>;
  let el: HTMLElement;
  let http: HttpTestingController;

  beforeEach(async () => {
    TestBed.configureTestingModule({
      imports: [WalletsPage],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(WalletsPage);
    el = fixture.nativeElement;
    http.expectOne(`${API}/wallets`).flush([{ id: 1, name: 'Ahorros' }]);
    await fixture.whenStable();
  });

  afterEach(() => http.verify());

  const walletNames = () => Array.from(el.querySelectorAll('.wallet-name')).map((n) => n.textContent?.trim());

  const movement = (id: number, type: 'INCOME' | 'EXPENSE', amount: number, description: string): Transaction => ({
    id, description, amount, type, date: '2026-12-01',
    category: { id: type === 'INCOME' ? 1 : 4, name: type === 'INCOME' ? 'Salario' : 'Alimentación' },
    wallet: { id: 1, name: 'Ahorros' },
  });

  function detail(balance: number, movements: Transaction[], totalMovements = movements.length): WalletDetail {
    return { id: 1, name: 'Ahorros', balance, movements, totalMovements };
  }

  const text = (selector: string) => el.querySelector(selector)?.textContent?.replace(/\s+/g, ' ').trim() ?? '';
  const buttons = () => Array.from(el.querySelectorAll('button')).map((b) => b.textContent?.trim());

  /** Opens "Ahorros" with its password and answers with the given detail. */
  async function openWallet(answer: WalletDetail = detail(0, [])) {
    clickButton(el, 'Ver saldo');
    await fixture.whenStable();
    typeInto(el, '#unlock-1', 'walletpass');
    submitForm(el, 'form.unlock');
    http.expectOne(`${API}/wallets/1/unlock`).flush(answer);
    await fixture.whenStable();
  }

  /** Opens a movement form, answers its categories and fills it in. */
  async function fillMovement(button: 'Agregar dinero' | 'Agregar gasto', amount: string) {
    clickButton(el, button);
    await fixture.whenStable();
    const type = button === 'Agregar dinero' ? 'INCOME' : 'EXPENSE';
    http.expectOne(`${API}/categories?type=${type}`).flush(
      type === 'INCOME' ? [{ id: 1, name: 'Salario', type }] : [{ id: 4, name: 'Alimentación', type }],
    );
    await fixture.whenStable();
    typeInto(el, '#tx-description', type === 'INCOME' ? 'Salario' : 'Mercado');
    typeInto(el, '#tx-amount', amount);
    const select = el.querySelector('#tx-category') as HTMLSelectElement;
    select.selectedIndex = 1;
    select.dispatchEvent(new Event('change'));
  }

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
    req.flush(detail(0, []));
    await fixture.whenStable();

    expect(el.querySelector('.balance')?.textContent?.replace(/\s/g, ' ')).toContain('$ 0,00');
  });

  // ---- Agregar dinero / Agregar gasto (spec 011) ----

  it('a closed wallet has no movement buttons and no history', () => {
    expect(buttons()).not.toContain('Agregar dinero');
    expect(buttons()).not.toContain('Agregar gasto');
    expect(el.querySelector('.history')).toBeNull();
  });

  it('an open wallet shows Agregar dinero and Agregar gasto', async () => {
    await openWallet();

    expect(buttons()).toContain('Agregar dinero');
    expect(buttons()).toContain('Agregar gasto');
  });

  it('adds money with the remembered password and updates balance and history', async () => {
    await openWallet();
    await fillMovement('Agregar dinero', '500000');
    submitForm(el, '[data-testid="movement-form"] form');

    const req = http.expectOne(`${API}/wallets/1/movements`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(expect.objectContaining({
      password: 'walletpass', type: 'INCOME', description: 'Salario', amount: 500000, categoryId: 1,
    }));
    const income = movement(9, 'INCOME', 500000, 'Salario');
    req.flush({ wallet: detail(500000, [income]), transaction: income }, { status: 201, statusText: 'Created' });
    await fixture.whenStable();

    expect(text('.balance')).toContain('$ 500.000,00');
    expect(el.querySelector('[data-testid="movement-form"]')).toBeNull();
    expect(text('[role="status"]')).toBe('Dinero agregado');
    expect(text('.history [data-testid="transaction"]')).toContain('Salario');
  });

  it('registers an expense as EXPENSE and confirms it', async () => {
    await openWallet(detail(500000, [movement(9, 'INCOME', 500000, 'Salario')]));
    await fillMovement('Agregar gasto', '120000');
    submitForm(el, '[data-testid="movement-form"] form');

    const req = http.expectOne(`${API}/wallets/1/movements`);
    expect(req.request.body.type).toBe('EXPENSE');
    const expense = movement(10, 'EXPENSE', 120000, 'Mercado');
    req.flush({ wallet: detail(380000, [expense, movement(9, 'INCOME', 500000, 'Salario')]), transaction: expense });
    await fixture.whenStable();

    expect(text('.balance')).toContain('$ 380.000,00');
    expect(text('[role="status"]')).toBe('Gasto registrado');
    // Newest first, as the API returns it.
    const rows = Array.from(el.querySelectorAll('.history [data-testid="transaction"]')).map((r) => r.textContent);
    expect(rows[0]).toContain('Mercado');
    expect(rows[1]).toContain('Salario');
  });

  it('keeps the form open with the error when the balance is not enough', async () => {
    await openWallet(detail(380000, []));
    await fillMovement('Agregar gasto', '1000000');
    submitForm(el, '[data-testid="movement-form"] form');

    http.expectOne(`${API}/wallets/1/movements`)
      .flush({ error: 'Saldo insuficiente en la billetera' }, { status: 400, statusText: 'Bad Request' });
    await fixture.whenStable();

    expect(text('[data-testid="movement-form"] [role="alert"]')).toContain('Saldo insuficiente en la billetera');
    expect((el.querySelector('#tx-amount') as HTMLInputElement).value).toBe('1000000');
    expect(text('.balance')).toContain('$ 380.000,00');
  });

  it('Cancelar closes the form without calling the API', async () => {
    await openWallet();
    await fillMovement('Agregar dinero', '10');
    clickButton(el, 'Cancelar');
    await fixture.whenStable();

    expect(el.querySelector('[data-testid="movement-form"]')).toBeNull();
    // http.verify() in afterEach proves no movement request was sent.
  });

  // ---- Historial (spec 011) ----

  it('shows the history with + and − and no wallet label', async () => {
    await openWallet(detail(380000, [movement(10, 'EXPENSE', 120000, 'Mercado'), movement(9, 'INCOME', 500000, 'Salario')]));

    const rows = Array.from(el.querySelectorAll('.history [data-testid="transaction"]'));
    expect(rows).toHaveLength(2);
    expect(rows[0].querySelector('.amount')?.textContent).toContain('−');
    expect(rows[1].querySelector('.amount')?.textContent).toContain('+');
    expect(el.querySelector('.history .wallet-tag')).toBeNull();
    expect(el.querySelector('[data-testid="history-more"]')).toBeNull();
  });

  it('shows the empty text when the wallet has no movements', async () => {
    await openWallet();

    expect(text('.history')).toContain('Esta billetera todavía no tiene movimientos.');
  });

  it('says how many movements there are when only the latest are shown', async () => {
    const ten = Array.from({ length: 10 }, (_, i) => movement(20 - i, 'INCOME', 1, `M${i}`));
    await openWallet(detail(10, ten, 12));

    expect(text('[data-testid="history-more"]')).toContain('Mostrando 10 de 12 movimientos.');
    const links = Array.from(el.querySelectorAll('[data-testid="history-more"] a')).map((a) => a.getAttribute('href'));
    expect(links).toEqual(['/incomes', '/expenses']);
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
