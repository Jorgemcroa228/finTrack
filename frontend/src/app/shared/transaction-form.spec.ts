import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';

import { API, clickButton, submitForm, typeInto } from '../../testing/test-helpers';
import { Transaction, TransactionInput } from '../core/finance/finance.models';
import { TransactionForm } from './transaction-form';

describe('TransactionForm', () => {
  let fixture: ComponentFixture<TransactionForm>;
  let el: HTMLElement;
  let http: HttpTestingController;
  let saved: TransactionInput[];

  async function render(editing: Transaction | null = null, extra: Record<string, unknown> = {}) {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(TransactionForm);
    fixture.componentRef.setInput('type', 'EXPENSE');
    fixture.componentRef.setInput('editing', editing);
    for (const [name, value] of Object.entries(extra)) {
      fixture.componentRef.setInput(name, value);
    }
    saved = [];
    fixture.componentInstance.saved.subscribe((v) => saved.push(v));
    el = fixture.nativeElement;
    await fixture.whenStable();
    http.expectOne(`${API}/categories?type=EXPENSE`).flush([
      { id: 4, name: 'Alimentación', type: 'EXPENSE' },
      { id: 5, name: 'Transporte', type: 'EXPENSE' },
    ]);
    await fixture.whenStable();
  }

  afterEach(() => http.verify());

  const selectCategory = (index: number) => {
    const select = el.querySelector('#tx-category') as HTMLSelectElement;
    select.selectedIndex = index;
    select.dispatchEvent(new Event('change'));
  };

  it('shows only the categories of its type', async () => {
    await render();
    const options = Array.from(el.querySelectorAll('#tx-category option')).map((o) => o.textContent?.trim());

    expect(options).toEqual(['Elige una categoría', 'Alimentación', 'Transporte']);
  });

  it('does not emit and shows errors when invalid', async () => {
    await render();
    typeInto(el, '#tx-amount', '0');
    submitForm(el);
    await fixture.whenStable();

    expect(saved).toEqual([]);
    expect(el.querySelectorAll('.field-error').length).toBeGreaterThanOrEqual(3);
  });

  it('rejects a future date and more than 2 decimals', async () => {
    await render();
    typeInto(el, '#tx-description', 'Taxi');
    typeInto(el, '#tx-amount', '10.555');
    typeInto(el, '#tx-date', '2999-01-01');
    selectCategory(2);
    submitForm(el);
    await fixture.whenStable();

    expect(saved).toEqual([]);
    expect(el.textContent).toContain('máximo 2 decimales');
    expect(el.textContent).toContain('no sea futura');
  });

  it('emits the transaction when valid', async () => {
    await render();
    typeInto(el, '#tx-description', '  Mercado ');
    typeInto(el, '#tx-amount', '120.5');
    typeInto(el, '#tx-date', '2026-12-01');
    selectCategory(1);
    submitForm(el);

    expect(saved).toEqual([{ type: 'EXPENSE', description: 'Mercado', amount: 120.5, date: '2026-12-01', categoryId: 4 }]);
  });

  it('is pre-filled when editing', async () => {
    await render({
      id: 3, description: 'Bus', amount: 5, type: 'EXPENSE', date: '2026-11-30', category: { id: 5, name: 'Transporte' },
    });

    expect((el.querySelector('#tx-description') as HTMLInputElement).value).toBe('Bus');
    expect((el.querySelector('#tx-category') as HTMLSelectElement).selectedOptions[0].textContent?.trim()).toBe('Transporte');
    expect(el.textContent).toContain('Guardar cambios');
  });

  it('has no Cancelar when creating, unless it is cancellable', async () => {
    await render();
    expect(Array.from(el.querySelectorAll('button')).map((b) => b.textContent?.trim())).toEqual(['Agregar gasto']);
  });

  it('accepts a custom button text and a Cancelar button (wallets, spec 011)', async () => {
    await render(null, { submitText: 'Agregar gasto a la billetera', cancellable: true });
    let cancelled = 0;
    fixture.componentInstance.cancelled.subscribe(() => cancelled++);

    expect(Array.from(el.querySelectorAll('button')).map((b) => b.textContent?.trim()))
      .toEqual(['Agregar gasto a la billetera', 'Cancelar']);
    clickButton(el, 'Cancelar');
    expect(cancelled).toBe(1);
  });
});
