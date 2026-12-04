import { DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { apiErrorMessage } from '../../core/api-error';
import { WalletDetail, WalletService, WalletSummary } from '../../core/wallet.service';

@Component({
  selector: 'app-wallets-page',
  imports: [ReactiveFormsModule, DecimalPipe],
  templateUrl: './wallets.page.html',
  styleUrl: './wallets.page.css',
})
export class WalletsPage {
  private readonly walletService = inject(WalletService);
  private readonly fb = inject(NonNullableFormBuilder);

  protected readonly wallets = signal<WalletSummary[]>([]);
  protected readonly unlocked = signal<Record<number, WalletDetail>>({});
  protected readonly openId = signal<number | null>(null);
  protected readonly listError = signal<string | null>(null);
  protected readonly createError = signal<string | null>(null);
  protected readonly unlockError = signal<string | null>(null);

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
    this.walletService.unlock(id, this.unlockForm.getRawValue().password).subscribe({
      next: (detail) => {
        this.unlocked.update((map) => ({ ...map, [id]: detail }));
        this.openId.set(null);
      },
      error: (err) => this.unlockError.set(apiErrorMessage(err)),
    });
  }
}
