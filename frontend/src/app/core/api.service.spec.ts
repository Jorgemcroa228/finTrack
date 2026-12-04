import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { ApiService, SunnyResponse } from './api.service';

describe('ApiService', () => {
  let service: ApiService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ApiService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('getSunny() calls GET http://localhost:3000/api/sunny', () => {
    let result: SunnyResponse | undefined;
    service.getSunny().subscribe((res) => (result = res));

    const req = httpMock.expectOne('http://localhost:3000/api/sunny');
    expect(req.request.method).toBe('GET');
    req.flush({ status: 'ok' });

    expect(result).toEqual({ status: 'ok' });
  });
});
