import { DatePipe } from '@angular/common';
import { Component, input, output } from '@angular/core';

import { Transaction } from '../core/finance/finance.models';
import { MoneyPipe } from './money.pipe';

/** Incomes or expenses as a list; edit and delete (with confirmation) are optional. */
@Component({
  selector: 'app-transaction-list',
  imports: [MoneyPipe, DatePipe],
  template: `
    @if (transactions().length) {
      <ul class="list">
        @for (tx of transactions(); track tx.id) {
          <li class="item" data-testid="transaction">
            <div class="main">
              <span class="description">{{ tx.description }}</span>
              <span class="meta">
                {{ tx.category.name }} · {{ tx.date | date: 'd MMM y' : 'UTC' }}
                @if (showWallet() && tx.wallet; as wallet) {
                  · <span class="wallet-tag">Billetera: {{ wallet.name }}</span>
                }
              </span>
            </div>
            <span class="amount" [class.expense]="tx.type === 'EXPENSE'">
              {{ tx.type === 'EXPENSE' ? '−' : '+' }} {{ tx.amount | money }}
            </span>
            @if (actions()) {
              <div class="buttons">
                <button type="button" class="link-btn" (click)="edit.emit(tx)" [attr.aria-label]="'Editar ' + tx.description">Editar</button>
                <button type="button" class="link-btn danger-text" (click)="confirmRemove(tx)" [attr.aria-label]="'Eliminar ' + tx.description">Eliminar</button>
              </div>
            }
          </li>
        }
      </ul>
    } @else {
      <p class="hint">{{ emptyText() }}</p>
    }
  `,
  styles: `
    .list { list-style: none; margin: 0; padding: 0; }
    .item { display: grid; grid-template-columns: 1fr auto auto; align-items: center; gap: 0.75rem;
      padding: 0.75rem 0; border-bottom: 1px solid var(--sky-blue-light); }
    .item:last-child { border-bottom: none; }
    .main { display: grid; gap: 0.15rem; min-width: 0; }
    .description { font-weight: 600; overflow-wrap: anywhere; }
    .meta { color: #475569; font-size: 0.85rem; }
    .wallet-tag { font-weight: 600; color: var(--sky-blue-text); }
    .amount { font-weight: 700; color: #15803d; font-variant-numeric: tabular-nums; white-space: nowrap; }
    .amount.expense { color: var(--danger); }
    .buttons { display: flex; gap: 0.5rem; }
    .link-btn { background: none; border: none; padding: 0.25rem; font: inherit; font-weight: 600;
      color: var(--sky-blue-text); cursor: pointer; text-decoration: underline; }
    .link-btn:active { transform: scale(0.97); }
    .danger-text { color: var(--danger); }
    @media (max-width: 560px) {
      .item { grid-template-columns: 1fr auto; }
      .buttons { grid-column: 1 / -1; }
    }
  `,
})
export class TransactionList {
  readonly transactions = input.required<Transaction[]>();
  readonly actions = input(true);
  readonly emptyText = input('No hay movimientos todavía.');
  /** "Billetera: X" label (spec 011); off inside the wallet's own history. */
  readonly showWallet = input(true);
  readonly edit = output<Transaction>();
  readonly remove = output<Transaction>();

  protected confirmRemove(tx: Transaction): void {
    if (confirm(`¿Eliminar "${tx.description}"? Esta acción no se puede deshacer.`)) {
      this.remove.emit(tx);
    }
  }
}
