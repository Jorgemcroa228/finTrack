import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute } from '@angular/router';

import { API, clickButton, submitForm, typeInto } from '../../../testing/test-helpers';
import { TransactionType } from '../../core/finance/finance.models';
import { TransactionsPage } from './transactions.page';

describe('TransactionsPage', () => {
  let fixture: ComponentFixture<TransactionsPage>;
  let el: HTMLElement;
  let http: HttpTestingController;

  const mercado = { id: 3, description: 'Mercado', amount: 120.5, type: 'EXPENSE', date: '2026-12-01', category: { id: 4, name: 'Alimentación' } };
  const listUrl = (type: TransactionType) => (r: { url: string; params: { get(k: string): string | null } }) =>
    r.url === `${API}/transactions` && r.params.get('type') === type;

  async function render(type: TransactionType, list: unknown[]) {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ActivatedRoute, useValue: { snapshot: { data: { type } } } },
      ],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(TransactionsPage);
    el = fixture.nativeElement;
    http.expectOne(listUrl(type)).flush(list);
    await fixture.whenStable();
    http.expectOne(`${API}/categories?type=${type}`).flush(
      type === 'EXPENSE' ? [{ id: 4, name: 'Alimentación', type }] : [{ id: 1, name: 'Salario', type }],
    );
    await fixture.whenStable();
  }

  afterEach(() => {
    http.verify();
    vi.restoreAllMocks();
  });

  it('shows the expenses page with its list and total', async () => {
    await render('EXPENSE', [mercado]);

    expect(el.querySelector('h1')?.textContent).toContain('Gastos');
    expect(el.querySelectorAll('[data-testid="transaction"]').length).toBe(1);
    expect(el.textContent?.replace(/\s/g, ' ')).toContain('total $ 120,50');
  });

  it('shows the incomes page with income categories', async () => {
    await render('INCOME', []);

    expect(el.querySelector('h1')?.textContent).toContain('Ingresos');
    expect(el.textContent).toContain('Salario');
    expect(el.textContent).toContain('Todavía no has registrado ingresos');
  });

  it('creates an expense and reloads the list', async () => {
    await render('EXPENSE', []);
    typeInto(el, '#tx-description', 'Mercado');
    typeInto(el, '#tx-amount', '120.5');
    typeInto(el, '#tx-date', '2026-12-01');
    const select = el.querySelector('#tx-category') as HTMLSelectElement;
    select.selectedIndex = 1;
    select.dispatchEvent(new Event('change'));
    submitForm(el);

    const req = http.expectOne((r) => r.method === 'POST' && r.url === `${API}/transactions`);
    expect(req.request.body).toEqual({ type: 'EXPENSE', description: 'Mercado', amount: 120.5, date: '2026-12-01', categoryId: 4 });
    req.flush(mercado, { status: 201, statusText: 'Created' });
    http.expectOne(listUrl('EXPENSE')).flush([mercado]);
    await fixture.whenStable();

    expect(el.querySelectorAll('[data-testid="transaction"]').length).toBe(1);
    expect((el.querySelector('#tx-description') as HTMLInputElement).value).toBe('');
  });

  it('edits an expense', async () => {
    await render('EXPENSE', [mercado]);
    clickButton(el, 'Editar');
    await fixture.whenStable();
    expect(el.textContent).toContain('Editar gasto');
    typeInto(el, '#tx-description', 'Mercado grande');
    submitForm(el);

    const req = http.expectOne((r) => r.method === 'PUT' && r.url === `${API}/transactions/3`);
    expect(req.request.body.description).toBe('Mercado grande');
    req.flush({ ...mercado, description: 'Mercado grande' });
    http.expectOne(listUrl('EXPENSE')).flush([{ ...mercado, description: 'Mercado grande' }]);
    await fixture.whenStable();

    expect(el.textContent).toContain('Nuevo gasto');
    expect(el.textContent).toContain('Mercado grande');
  });

  it('deletes after confirming and shows backend errors', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    await render('EXPENSE', [mercado]);
    clickButton(el, 'Eliminar');

    http
      .expectOne((r) => r.method === 'DELETE' && r.url === `${API}/transactions/3`)
      .flush({ error: 'Movimiento no encontrado' }, { status: 404, statusText: 'Not Found' });
    await fixture.whenStable();

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('Movimiento no encontrado');
  });
});
