import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { Transaction, TransactionInput } from './finance/finance.models';

export interface WalletSummary {
  id: number;
  name: string;
}

/** Unlocked wallet: computed balance and its latest movements, newest first (spec 011). */
export interface WalletDetail extends WalletSummary {
  balance: number;
  movements: Transaction[];
  totalMovements: number;
}

export interface WalletMovementResult {
  wallet: WalletDetail;
  transaction: Transaction;
}

@Injectable({ providedIn: 'root' })
export class WalletService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/wallets`;

  list(): Observable<WalletSummary[]> {
    return this.http.get<WalletSummary[]>(this.url);
  }

  create(name: string, password: string): Observable<WalletSummary> {
    return this.http.post<WalletSummary>(this.url, { name, password });
  }

  unlock(id: number, password: string): Observable<WalletDetail> {
    return this.http.post<WalletDetail>(`${this.url}/${id}/unlock`, { password });
  }

  /** "Agregar dinero" (INCOME) or "Agregar gasto" (EXPENSE); the wallet password is sent again. */
  addMovement(id: number, password: string, movement: TransactionInput): Observable<WalletMovementResult> {
    return this.http.post<WalletMovementResult>(`${this.url}/${id}/movements`, { password, ...movement });
  }
}
