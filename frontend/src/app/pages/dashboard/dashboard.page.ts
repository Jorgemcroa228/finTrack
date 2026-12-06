import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

import { apiErrorMessage } from '../../core/api-error';
import { DashboardSummary } from '../../core/finance/finance.models';
import { FinanceService } from '../../core/finance/finance.service';
import { CategoryBarChart } from '../../shared/category-bar-chart';
import { MoneyPipe } from '../../shared/money.pipe';
import { TransactionList } from '../../shared/transaction-list';

@Component({
  selector: 'app-dashboard-page',
  imports: [MoneyPipe, CategoryBarChart, TransactionList, RouterLink],
  templateUrl: './dashboard.page.html',
  styleUrls: ['../finance.css', './dashboard.page.css'],
})
export class DashboardPage {
  protected readonly summary = signal<DashboardSummary | null>(null);
  protected readonly error = signal<string | null>(null);

  constructor() {
    inject(FinanceService).dashboard().subscribe({
      next: (summary) => this.summary.set(summary),
      error: (err) => this.error.set(apiErrorMessage(err)),
    });
  }
}
