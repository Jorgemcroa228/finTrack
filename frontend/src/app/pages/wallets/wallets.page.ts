import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';

import { apiErrorMessage } from '../../core/api-error';
import { TransactionInput, TransactionType } from '../../core/finance/finance.models';
import { WalletDetail, WalletService, WalletSummary } from '../../core/wallet.service';
import { MoneyPipe } from '../../shared/money.pipe';
import { TransactionForm } from '../../shared/transaction-form';
import { TransactionList } from '../../shared/transaction-list';

/** Which movement form is open: "Agregar dinero" (INCOME) or "Agregar gasto" (EXPENSE) of one wallet. */
interface OpenMovement {
  walletId: number;
  type: TransactionType;
}

@Component({
  selector: 'app-wallets-page',
  imports: [ReactiveFormsModule, RouterLink, MoneyPipe, TransactionForm, TransactionList],
  templateUrl: './wallets.page.html',
  styleUrl: './wallets.page.css',
})
export class WalletsPage {
  private readonly walletService = inject(WalletService);
  private readonly fb = inject(NonNullableFormBuilder);

  /**
   * Password of each unlocked wallet, kept only in memory while this page is open (spec 011):
   * the server needs it again for every movement. Never stored in the browser or sent in a URL.
   */
  private readonly passwords = new Map<number, string>();

  protected readonly wallets = signal<WalletSummary[]>([]);
  protected readonly unlocked = signal<Record<number, WalletDetail>>({});
  protected readonly openId = signal<number | null>(null);
  protected readonly listError = signal<string | null>(null);
  protected readonly createError = signal<string | null>(null);
  protected readonly unlockError = signal<string | null>(null);

  protected readonly movement = signal<OpenMovement | null>(null);
  protected readonly movementBusy = signal(false);
  protected readonly movementError = signal<string | null>(null);
  /** Last confirmation per wallet ("Dinero agregado" / "Gasto registrado"), read by screen readers. */
  protected readonly movementStatus = signal<Record<number, string>>({});

  protected readonly createForm = this.fb.group({
    name: ['', [Validators.required, Validators.maxLength(100)]],
    password: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
  });
  protected readonly unlockForm = this.fb.group({
    password: ['', [Validators.required]],
  });

  constructor() {
    this.walletService.list().subscribe({
      next: (wallets) => this.wallets.set(wallets),
      error: (err) => this.listError.set(apiErrorMessage(err)),
    });
  }

  protected create(): void {
    if (this.createForm.invalid) {
      this.createForm.markAllAsTouched();
      return;
    }
    this.createError.set(null);
    const { name, password } = this.createForm.getRawValue();
    this.walletService.create(name.trim(), password).subscribe({
      next: (wallet) => {
        this.wallets.update((list) => [...list, wallet].sort((a, b) => a.name.localeCompare(b.name)));
        this.createForm.reset();
      },
      error: (err) => this.createError.set(apiErrorMessage(err)),
    });
  }

  protected startUnlock(id: number): void {
    this.openId.set(id);
    this.unlockError.set(null);
    this.unlockForm.reset();
  }

  protected unlock(id: number): void {
    if (this.unlockForm.invalid) {
      this.unlockForm.markAllAsTouched();
      return;
    }
    this.unlockError.set(null);
    const password = this.unlockForm.getRawValue().password;
    this.walletService.unlock(id, password).subscribe({
      next: (detail) => {
        this.passwords.set(id, password);
        this.unlocked.update((map) => ({ ...map, [id]: detail }));
        this.openId.set(null);
      },
      error: (err) => this.unlockError.set(apiErrorMessage(err)),
    });
  }

  protected openMovement(walletId: number, type: TransactionType): void {
    this.movement.set({ walletId, type });
    this.movementError.set(null);
    this.setStatus(walletId, '');
  }

  protected cancelMovement(): void {
    this.movement.set(null);
    this.movementError.set(null);
  }

  protected addMovement(walletId: number, input: TransactionInput): void {
    const password = this.passwords.get(walletId);
    if (!password) {
      this.movementError.set('Vuelve a abrir la billetera con su contraseña.');
      return;
    }
    this.movementBusy.set(true);
    this.movementError.set(null);
    this.walletService.addMovement(walletId, password, input).subscribe({
      next: ({ wallet }) => {
        this.unlocked.update((map) => ({ ...map, [walletId]: wallet }));
        this.movement.set(null);
        this.movementBusy.set(false);
        this.setStatus(walletId, input.type === 'INCOME' ? 'Dinero agregado' : 'Gasto registrado');
      },
      error: (err) => {
        // The form stays open with its data so the user can fix it.
        this.movementError.set(apiErrorMessage(err));
        this.movementBusy.set(false);
      },
    });
  }

  private setStatus(walletId: number, text: string): void {
    this.movementStatus.update((map) => ({ ...map, [walletId]: text }));
  }
}
