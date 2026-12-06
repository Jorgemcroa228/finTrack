import { TestBed } from '@angular/core/testing';

import { CategoryBarChart } from './category-bar-chart';

describe('CategoryBarChart', () => {
  async function render(data: { category: string; total: number }[]) {
    const fixture = TestBed.createComponent(CategoryBarChart);
    fixture.componentRef.setInput('data', data);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('orders the bars from highest to lowest with proportional width', async () => {
    const el = await render([
      { category: 'Alimentación', total: 300 },
      { category: 'Vivienda', total: 1500 },
    ]);
    const bars = Array.from(el.querySelectorAll('[data-testid="bar"]'));

    expect(bars.map((b) => b.querySelector('.label')?.textContent)).toEqual(['Vivienda', 'Alimentación']);
    expect((bars[0].querySelector('.fill') as HTMLElement).style.width).toBe('100%');
    expect((bars[1].querySelector('.fill') as HTMLElement).style.width).toBe('20%');
  });

  it('shows a message without expenses', async () => {
    const el = await render([]);

    expect(el.querySelector('[data-testid="bar"]')).toBeNull();
    expect(el.textContent).toContain('Aún no tienes gastos');
  });
});
