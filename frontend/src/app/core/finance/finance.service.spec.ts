import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { API } from '../../../testing/test-helpers';
import { todayIso } from './finance.models';
import { FinanceService } from './finance.service';

describe('FinanceService', () => {
  let service: FinanceService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(FinanceService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('requests the categories of a type only once', () => {
    service.categories('EXPENSE').subscribe();
    service.categories('EXPENSE').subscribe();

    http.expectOne(`${API}/categories?type=EXPENSE`).flush([]);
  });

  it('lists transactions of a type with an optional range', () => {
    service.list('INCOME', '2026-12-01').subscribe();

    const req = http.expectOne((r) => r.url === `${API}/transactions`);
    expect(req.request.params.get('type')).toBe('INCOME');
    expect(req.request.params.get('from')).toBe('2026-12-01');
    expect(req.request.params.has('to')).toBe(false);
    req.flush([]);
  });

  it('creates, updates and deletes', () => {
    const input = { type: 'EXPENSE' as const, description: 'Mercado', amount: 10, date: '2026-12-01', categoryId: 4 };
    service.create(input).subscribe();
    service.update(3, input).subscribe();
    service.remove(3).subscribe();

    const create = http.expectOne((r) => r.method === 'POST' && r.url === `${API}/transactions`);
    expect(create.request.body).toEqual(input);
    create.flush({});
    http.expectOne((r) => r.method === 'PUT' && r.url === `${API}/transactions/3`).flush({});
    http.expectOne((r) => r.method === 'DELETE' && r.url === `${API}/transactions/3`).flush(null);
  });

  it('gets the dashboard and sends chat messages with history', () => {
    service.dashboard().subscribe();
    service.chat('Hola', [{ role: 'user', text: 'Antes' }]).subscribe();

    http.expectOne(`${API}/dashboard`).flush({});
    const chat = http.expectOne(`${API}/assistant/chat`);
    expect(chat.request.body).toEqual({ message: 'Hola', history: [{ role: 'user', text: 'Antes' }] });
    chat.flush({ answer: 'Hola', toolsUsed: [] });
  });

  it('todayIso uses the local date', () => {
    expect(todayIso(new Date(2026, 11, 5, 23, 30))).toBe('2026-12-05');
  });
});
