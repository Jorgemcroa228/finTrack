import { Component, computed, input } from '@angular/core';

import { CategoryTotal } from '../core/finance/finance.models';
import { MoneyPipe } from './money.pipe';

/**
 * Horizontal bar chart in plain HTML/CSS. Each bar also shows its label and
 * value as text, so it reads without colour and with a screen reader.
 */
@Component({
  selector: 'app-category-bar-chart',
  imports: [MoneyPipe],
  template: `
    @if (bars().length) {
      <ul class="chart" aria-label="Gastos por categoría">
        @for (bar of bars(); track bar.category) {
          <li class="row" data-testid="bar">
            <span class="label">{{ bar.category }}</span>
            <span class="track"><span class="fill" [style.width.%]="bar.percent"></span></span>
            <span class="value">{{ bar.total | money }}</span>
          </li>
        }
      </ul>
    } @else {
      <p class="hint">Aún no tienes gastos registrados.</p>
    }
  `,
  styles: `
    .chart { list-style: none; margin: 0; padding: 0; display: grid; gap: 0.75rem; }
    .row { display: grid; grid-template-columns: minmax(6rem, 9rem) 1fr auto; align-items: center; gap: 0.75rem; }
    .label { font-weight: 600; color: var(--sky-blue-dark); }
    .track { height: 0.75rem; border-radius: 999px; background: var(--sky-blue-light); overflow: hidden; }
    .fill { display: block; height: 100%; border-radius: inherit; background: var(--sky-blue-text); }
    .value { font-variant-numeric: tabular-nums; }
    @media (max-width: 480px) {
      .row { grid-template-columns: 1fr auto; }
      .track { grid-column: 1 / -1; grid-row: 2; }
    }
  `,
})
export class CategoryBarChart {
  readonly data = input.required<CategoryTotal[]>();

  protected readonly bars = computed(() => {
    const items = [...this.data()].filter((d) => d.total > 0).sort((a, b) => b.total - a.total);
    const max = items[0]?.total ?? 0;
    return items.map((d) => ({ ...d, percent: max ? Math.max(2, (d.total / max) * 100) : 0 }));
  });
}
