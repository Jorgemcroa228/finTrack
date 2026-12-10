import { Component, OnInit, computed, inject, input, output, signal } from '@angular/core';
import {
  AbstractControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';

import { Transaction, TransactionInput, TransactionType, todayIso } from '../core/finance/finance.models';
import { FinanceService } from '../core/finance/finance.service';

function notInFuture(control: AbstractControl<string>): ValidationErrors | null {
  return control.value && control.value > todayIso() ? { future: true } : null;
}

/** Create or edit an income / expense. Same rules as the backend. */
@Component({
  selector: 'app-transaction-form',
  imports: [ReactiveFormsModule],
  template: `
    <form class="form" [formGroup]="form" (ngSubmit)="submit()" novalidate>
      <div class="grid">
        <div class="field">
          <label for="tx-description">Descripción</label>
          <input id="tx-description" type="text" formControlName="description" maxlength="255" />
          @if (show('description')) {
            <p class="field-error">Escribe una descripción.</p>
          }
        </div>
        <div class="field">
          <label for="tx-amount">Valor</label>
          <input id="tx-amount" type="number" inputmode="decimal" step="0.01" min="0.01" formControlName="amount" />
          @if (show('amount')) {
            <p class="field-error">El valor debe ser mayor que 0 y tener máximo 2 decimales.</p>
          }
        </div>
        <div class="field">
          <label for="tx-date">Fecha</label>
          <input id="tx-date" type="date" formControlName="date" [max]="today" />
          @if (show('date')) {
            <p class="field-error">Elige una fecha que no sea futura.</p>
          }
        </div>
        <div class="field">
          <label for="tx-category">Categoría</label>
          <select id="tx-category" formControlName="categoryId">
            <option [ngValue]="null" disabled>Elige una categoría</option>
            @for (category of categories(); track category.id) {
              <option [ngValue]="category.id">{{ category.name }}</option>
            }
          </select>
          @if (show('categoryId')) {
            <p class="field-error">Elige una categoría.</p>
          }
        </div>
      </div>
      <div class="actions">
        <button type="submit" class="wave-btn" [disabled]="busy()">{{ editing() ? 'Guardar cambios' : submitLabel() }}</button>
        @if (editing() || cancellable()) {
          <button type="button" class="wave-btn" (click)="cancelled.emit()">Cancelar</button>
        }
      </div>
    </form>
  `,
  styles: `
    .grid { display: grid; gap: 1rem; grid-template-columns: repeat(auto-fit, minmax(12rem, 1fr)); }
    .actions { display: flex; flex-wrap: wrap; gap: 0.75rem; }
  `,
})
export class TransactionForm implements OnInit {
  private readonly finance = inject(FinanceService);

  readonly type = input.required<TransactionType>();
  /** Transaction being edited; null to create a new one. */
  readonly editing = input<Transaction | null>(null);
  readonly busy = input(false);
  /** Overrides the create button text (e.g. "Agregar dinero" in a wallet, spec 011). */
  readonly submitText = input<string | null>(null);
  /** Shows "Cancelar" also when creating. */
  readonly cancellable = input(false);
  readonly saved = output<TransactionInput>();
  readonly cancelled = output<void>();

  protected readonly today = todayIso();
  protected readonly submitLabel = computed(
    () => this.submitText() ?? (this.type() === 'INCOME' ? 'Agregar ingreso' : 'Agregar gasto'),
  );
  protected readonly categories = signal<{ id: number; name: string }[]>([]);

  protected readonly form = inject(NonNullableFormBuilder).group({
    description: ['', [Validators.required, Validators.maxLength(255), Validators.pattern(/\S/)]],
    amount: [null as number | null, [Validators.required, Validators.min(0.01), Validators.pattern(/^\d+(\.\d{1,2})?$/)]],
    date: [todayIso(), [Validators.required, notInFuture]],
    categoryId: [null as number | null, [Validators.required]],
  });

  ngOnInit(): void {
    this.finance.categories(this.type()).subscribe((list) => this.categories.set(list));
    const tx = this.editing();
    if (tx) {
      this.form.setValue({ description: tx.description, amount: tx.amount, date: tx.date, categoryId: tx.category.id });
    }
  }

  protected show(name: keyof typeof this.form.controls): boolean {
    const control = this.form.controls[name];
    return control.touched && control.invalid;
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const value = this.form.getRawValue();
    this.saved.emit({
      type: this.type(),
      description: value.description.trim(),
      amount: Number(value.amount),
      date: value.date,
      categoryId: value.categoryId as number,
    });
  }

  /** Clears the form after a successful create. */
  reset(): void {
    this.form.reset({ description: '', amount: null, date: todayIso(), categoryId: null });
  }
}
