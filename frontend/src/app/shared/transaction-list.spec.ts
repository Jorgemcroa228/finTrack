import { TestBed } from '@angular/core/testing';

import { Transaction } from '../core/finance/finance.models';
import { TransactionList } from './transaction-list';
import { clickButton } from '../../testing/test-helpers';

describe('TransactionList', () => {
  const tx: Transaction = {
    id: 3, description: 'Mercado', amount: 120.5, type: 'EXPENSE', date: '2026-12-01', category: { id: 4, name: 'Alimentación' },
  };

  async function render(list: Transaction[], actions = true) {
    const fixture = TestBed.createComponent(TransactionList);
    fixture.componentRef.setInput('transactions', list);
    fixture.componentRef.setInput('actions', actions);
    const edits: Transaction[] = [];
    const removes: Transaction[] = [];
    fixture.componentInstance.edit.subscribe((t) => edits.push(t));
    fixture.componentInstance.remove.subscribe((t) => removes.push(t));
    await fixture.whenStable();
    return { el: fixture.nativeElement as HTMLElement, edits, removes };
  }

  afterEach(() => vi.restoreAllMocks());

  it('shows description, category and amount', async () => {
    const { el } = await render([tx]);
    const row = el.querySelector('[data-testid="transaction"]')!;

    expect(row.textContent).toContain('Mercado');
    expect(row.textContent).toContain('Alimentación');
    expect(row.textContent?.replace(/\s/g, ' ')).toContain('120,50');
  });

  it('emits edit', async () => {
    const { el, edits } = await render([tx]);
    clickButton(el, 'Editar');

    expect(edits).toEqual([tx]);
  });

  it('deletes only after confirming', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValueOnce(false).mockReturnValueOnce(true);
    const { el, removes } = await render([tx]);

    clickButton(el, 'Eliminar');
    expect(removes).toEqual([]);
    clickButton(el, 'Eliminar');
    expect(removes).toEqual([tx]);
    expect(confirm).toHaveBeenCalledTimes(2);
  });

  it('hides the actions and shows the empty text', async () => {
    const { el } = await render([tx], false);
    expect(el.querySelector('button')).toBeNull();

    const empty = await render([]);
    expect(empty.el.textContent).toContain('No hay movimientos');
  });
});
