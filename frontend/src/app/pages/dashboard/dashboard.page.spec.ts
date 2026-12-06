import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';

import { API } from '../../../testing/test-helpers';
import { DashboardPage } from './dashboard.page';

describe('DashboardPage', () => {
  let http: HttpTestingController;

  async function render(respond: (url: string) => void) {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(DashboardPage);
    respond(`${API}/dashboard`);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  afterEach(() => http.verify());

  const text = (el: HTMLElement, id: string) => el.querySelector(`[data-testid="${id}"]`)?.textContent?.replace(/\s/g, ' ');

  it('shows totals, balance, recent transactions and the chart', async () => {
    const el = await render((url) =>
      http.expectOne(url).flush({
        totalIncome: 5000, totalExpense: 3200.5, balance: 1799.5,
        recent: [{ id: 1, description: 'Mercado', amount: 200, type: 'EXPENSE', date: '2026-12-02', category: { id: 4, name: 'Alimentación' } }],
        expensesByCategory: [{ category: 'Vivienda', total: 1500 }],
      }),
    );

    expect(text(el, 'total-income')).toContain('5.000,00');
    expect(text(el, 'total-expense')).toContain('3.200,50');
    expect(text(el, 'balance')).toContain('1.799,50');
    expect(el.querySelector('[data-testid="balance"] .value')?.classList).not.toContain('negative');
    expect(el.querySelectorAll('[data-testid="transaction"]').length).toBe(1);
    expect(el.querySelector('app-transaction-list button')).toBeNull();
    expect(el.querySelectorAll('[data-testid="bar"]').length).toBe(1);
  });

  it('marks a negative balance', async () => {
    const el = await render((url) =>
      http.expectOne(url).flush({ totalIncome: 100, totalExpense: 250, balance: -150, recent: [], expensesByCategory: [] }),
    );

    expect(el.querySelector('[data-testid="balance"] .value')?.classList).toContain('negative');
    expect(el.textContent).toContain('Aún no tienes movimientos');
    expect(el.textContent).toContain('Aún no tienes gastos');
  });

  it('shows the backend error', async () => {
    const el = await render((url) =>
      http.expectOne(url).flush({ error: 'Falló' }, { status: 500, statusText: 'Error' }),
    );

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('Falló');
  });
});
