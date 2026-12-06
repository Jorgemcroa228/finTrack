import { Component, inject, signal, viewChild } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Observable } from 'rxjs';

import { apiErrorMessage } from '../../core/api-error';
import { Transaction, TransactionInput, TransactionType } from '../../core/finance/finance.models';
import { FinanceService } from '../../core/finance/finance.service';
import { MoneyPipe } from '../../shared/money.pipe';
import { TransactionForm } from '../../shared/transaction-form';
import { TransactionList } from '../../shared/transaction-list';

/** /incomes and /expenses: the same page, the type comes from the route data. */
@Component({
  selector: 'app-transactions-page',
  imports: [TransactionForm, TransactionList, MoneyPipe],
  templateUrl: './transactions.page.html',
  styleUrl: '../finance.css',
})
export class TransactionsPage {
  private readonly finance = inject(FinanceService);
  private readonly createForm = viewChild<TransactionForm>('createForm');

  protected readonly type: TransactionType = inject(ActivatedRoute).snapshot.data['type'] ?? 'EXPENSE';
  protected readonly title = this.type === 'INCOME' ? 'Ingresos' : 'Gastos';
  protected readonly noun = this.type === 'INCOME' ? 'ingreso' : 'gasto';
  protected readonly transactions = signal<Transaction[]>([]);
  protected readonly editing = signal<Transaction | null>(null);
  protected readonly busy = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly total = signal(0);

  constructor() {
    this.load();
  }

  protected create(input: TransactionInput): void {
    this.run(this.finance.create(input), () => this.createForm()?.reset());
  }

  protected update(input: TransactionInput): void {
    const tx = this.editing();
    if (tx) {
      this.run(this.finance.update(tx.id, input), () => this.editing.set(null));
    }
  }

  protected remove(tx: Transaction): void {
    this.run(this.finance.remove(tx.id), () => {
      if (this.editing()?.id === tx.id) this.editing.set(null);
    });
  }

  private run(request: Observable<unknown>, done: () => void): void {
    this.busy.set(true);
    this.error.set(null);
    request.subscribe({
      next: () => {
        done();
        this.load();
      },
      error: (err) => {
        this.error.set(apiErrorMessage(err));
        this.busy.set(false);
      },
    });
  }

  private load(): void {
    this.finance.list(this.type).subscribe({
      next: (list) => {
        this.transactions.set(list);
        this.total.set(list.reduce((sum, tx) => sum + tx.amount, 0));
        this.busy.set(false);
      },
      error: (err) => {
        this.error.set(apiErrorMessage(err));
        this.busy.set(false);
      },
    });
  }
}
