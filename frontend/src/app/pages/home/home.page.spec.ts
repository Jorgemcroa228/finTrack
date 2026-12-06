import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { HomePage } from './home.page';

describe('HomePage', () => {
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HomePage],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  async function render(respond: (url: string) => void) {
    const fixture = TestBed.createComponent(HomePage);
    respond('http://localhost:3000/api/sunny');
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('shows the text "fintrack"', async () => {
    const el = await render((url) => httpMock.expectOne(url).flush({ status: 'ok' }));
    expect(el.querySelector('h1')?.textContent).toContain('fintrack');
  });

  it('shows the sky background band', async () => {
    const el = await render((url) => httpMock.expectOne(url).flush({ status: 'ok' }));
    expect(el.querySelector('[data-testid="sky-hero"]')).not.toBeNull();
  });

  it('shows "API: ok" when /api/sunny answers ok', async () => {
    const el = await render((url) => httpMock.expectOne(url).flush({ status: 'ok' }));
    expect(el.querySelector('.api-status')?.textContent).toContain('API: ok');
  });

  it('shows "API: error" when /api/sunny fails', async () => {
    const el = await render((url) =>
      httpMock.expectOne(url).flush('down', { status: 500, statusText: 'Server Error' }),
    );
    expect(el.querySelector('.api-status')?.textContent).toContain('API: error');
  });

  it('includes the scroll animation', async () => {
    const el = await render((url) => httpMock.expectOne(url).flush({ status: 'ok' }));
    expect(el.querySelector('app-scroll-sequence')).not.toBeNull();
  });
});
