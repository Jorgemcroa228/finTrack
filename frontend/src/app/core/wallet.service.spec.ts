import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { API } from '../../testing/test-helpers';
import { WalletDetail, WalletService } from './wallet.service';

describe('WalletService', () => {
  let service: WalletService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(WalletService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('adds a movement with the wallet password in the body, never in the URL (spec 011)', () => {
    const wallet: WalletDetail = { id: 1, name: 'Ahorros', balance: 500000, movements: [], totalMovements: 1 };
    let balance = -1;

    service
      .addMovement(1, 'walletpass', { type: 'INCOME', description: 'Salario', amount: 500000, date: '2026-12-01', categoryId: 1 })
      .subscribe((result) => (balance = result.wallet.balance));

    const req = http.expectOne(`${API}/wallets/1/movements`);
    expect(req.request.method).toBe('POST');
    expect(req.request.urlWithParams).not.toContain('walletpass');
    expect(req.request.body).toEqual({
      password: 'walletpass', type: 'INCOME', description: 'Salario', amount: 500000, date: '2026-12-01', categoryId: 1,
    });
    req.flush({ wallet, transaction: {} }, { status: 201, statusText: 'Created' });
    expect(balance).toBe(500000);
  });
});
