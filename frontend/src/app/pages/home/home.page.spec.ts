import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { HomePage } from './home.page';

/** jsdom has no IntersectionObserver: this one lets the test fire it by hand. */
class FakeObserver {
  static last: FakeObserver | null = null;
  disconnected = false;
  observed: Element[] = [];
  constructor(private readonly callback: IntersectionObserverCallback) {
    FakeObserver.last = this;
  }
  observe(el: Element): void {
    this.observed.push(el);
  }
  disconnect(): void {
    this.disconnected = true;
  }
  fire(isIntersecting: boolean): void {
    this.callback([{ isIntersecting } as IntersectionObserverEntry], this as unknown as IntersectionObserver);
  }
}

describe('HomePage', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    FakeObserver.last = null;
    TestBed.configureTestingModule({
      imports: [HomePage],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify(); // no request at all: the page no longer calls /api/sunny
    vi.unstubAllGlobals();
  });

  async function render() {
    const fixture = TestBed.createComponent(HomePage);
    await fixture.whenStable();
    return { fixture, el: fixture.nativeElement as HTMLElement };
  }

  const tagline = (el: HTMLElement) => el.querySelector('.tagline') as HTMLElement;

  it('no longer shows "fintrack" nor "API:" and does not call /api/sunny', async () => {
    const { el } = await render();

    expect(el.textContent).not.toContain('API:');
    expect(el.querySelector('.api-status')).toBeNull();
    expect(el.textContent).not.toContain('fintrack'); // the old lowercase title
  });

  it('shows the brand title and paragraph', async () => {
    const { el } = await render();

    expect(el.querySelector('h2.tagline-title')?.textContent?.trim()).toBe('Toma el control de tus finanzas.');
    expect(el.querySelector('.tagline-text')?.textContent?.trim()).toBe('Pequeños registros, grandes logros.');
  });

  it('has a single h1, "FINTRACK", in the wallet stage (spec 008)', async () => {
    const { el } = await render();
    const titles = el.querySelectorAll('h1');

    expect(titles.length).toBe(1);
    expect(titles[0].textContent?.trim()).toBe('FINTRACK');
    expect(titles[0].classList).toContain('brand-title');
    expect(titles[0].closest('app-scroll-sequence .stage')).not.toBeNull();
  });

  it('keeps the sky band and the wallet animation', async () => {
    const { el } = await render();

    expect(el.querySelector('[data-testid="sky-hero"]')).not.toBeNull();
    expect(el.querySelector('app-scroll-sequence')).not.toBeNull();
  });

  it('slides in only when the tagline reaches the screen, once', async () => {
    vi.stubGlobal('IntersectionObserver', FakeObserver);
    const { fixture, el } = await render();

    expect(FakeObserver.last?.observed).toEqual([tagline(el)]);
    expect(tagline(el).classList).not.toContain('is-visible');

    FakeObserver.last!.fire(false);
    await fixture.whenStable();
    expect(tagline(el).classList).not.toContain('is-visible');

    FakeObserver.last!.fire(true);
    await fixture.whenStable();
    expect(tagline(el).classList).toContain('is-visible');
    expect(FakeObserver.last!.disconnected).toBe(true);
  });

  it('is visible from the start with reduced motion', async () => {
    vi.stubGlobal('IntersectionObserver', FakeObserver);
    Object.defineProperty(window, 'matchMedia', {
      configurable: true,
      value: (query: string) => ({ matches: query.includes('reduce') }),
    });
    try {
      const { el } = await render();

      expect(tagline(el).classList).toContain('is-visible');
      expect(FakeObserver.last).toBeNull();
    } finally {
      delete (window as { matchMedia?: unknown }).matchMedia;
    }
  });

  it('is visible from the start without IntersectionObserver', async () => {
    vi.stubGlobal('IntersectionObserver', undefined);
    const { el } = await render();

    expect(tagline(el).classList).toContain('is-visible');
  });

  it('disconnects the observer when the page is destroyed', async () => {
    vi.stubGlobal('IntersectionObserver', FakeObserver);
    const { fixture } = await render();

    fixture.destroy();
    expect(FakeObserver.last!.disconnected).toBe(true);
  });
});
