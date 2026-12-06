import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, shareReplay } from 'rxjs';

import { environment } from '../../../environments/environment';
import {
  Category,
  ChatResponse,
  ChatTurn,
  DashboardSummary,
  Transaction,
  TransactionInput,
  TransactionType,
} from './finance.models';

/** Incomes, expenses, categories, dashboard and assistant (spec 005). */
@Injectable({ providedIn: 'root' })
export class FinanceService {
  private readonly http = inject(HttpClient);
  private readonly api = environment.apiUrl;
  private readonly categoryCache = new Map<TransactionType, Observable<Category[]>>();

  /** Default categories never change, so each type is requested once. */
  categories(type: TransactionType): Observable<Category[]> {
    let cached = this.categoryCache.get(type);
    if (!cached) {
      cached = this.http
        .get<Category[]>(`${this.api}/categories`, { params: { type } })
        .pipe(shareReplay({ bufferSize: 1, refCount: false }));
      this.categoryCache.set(type, cached);
    }
    return cached;
  }

  list(type: TransactionType, from?: string, to?: string): Observable<Transaction[]> {
    let params = new HttpParams().set('type', type);
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return this.http.get<Transaction[]>(`${this.api}/transactions`, { params });
  }

  create(input: TransactionInput): Observable<Transaction> {
    return this.http.post<Transaction>(`${this.api}/transactions`, input);
  }

  update(id: number, input: TransactionInput): Observable<Transaction> {
    return this.http.put<Transaction>(`${this.api}/transactions/${id}`, input);
  }

  remove(id: number): Observable<void> {
    return this.http.delete<void>(`${this.api}/transactions/${id}`);
  }

  dashboard(): Observable<DashboardSummary> {
    return this.http.get<DashboardSummary>(`${this.api}/dashboard`);
  }

  chat(message: string, history: ChatTurn[]): Observable<ChatResponse> {
    return this.http.post<ChatResponse>(`${this.api}/assistant/chat`, { message, history });
  }
}
