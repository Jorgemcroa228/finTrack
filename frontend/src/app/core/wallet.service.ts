import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';

export interface WalletSummary {
  id: number;
  name: string;
}

export interface WalletDetail extends WalletSummary {
  balance: number;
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
}
