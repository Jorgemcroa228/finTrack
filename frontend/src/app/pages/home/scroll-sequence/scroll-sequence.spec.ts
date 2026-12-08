import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';

import { FRAME_COUNT, framePath } from './frames';
import { ScrollSequence, WALLET_DELAY_MS } from './scroll-sequence';

/** Image stand-in: jsdom never loads images, so tests fire onload by hand. */
class FakeImage {
  static all: FakeImage[] = [];
  onload: (() => void) | null = null;
  src = '';
  constructor() {
    FakeImage.all.push(this);
  }
  static load(index: number): void {
    const img = FakeImage.all.find((i) => i.src === framePath(index));
    img?.onload?.();
  }
  static loadAll(): void {
    FakeImage.all.forEach((i) => i.onload?.());
  }
}

describe('ScrollSequence', () => {
  const VIEWPORT = window.innerHeight;
  const SCROLLABLE = 3000; // section height minus the viewport
  let drawImage: ReturnType<typeof vi.fn>;
  let clearRect: ReturnType<typeof vi.fn>;
  let rafQueue: FrameRequestCallback[];
  let sectionTop: number;

  const drawnSrcs = () => drawImage.mock.calls.map((c) => (c[0] as FakeImage).src);
  const lastDrawn = () => drawnSrcs().at(-1);

  function mockReducedMotion(reduce: boolean): void {
    Object.defineProperty(window, 'matchMedia', {
      configurable: true,
      value: (query: string) => ({ matches: reduce && query.includes('reduce') }),
    });
  }

  async function render() {
    TestBed.configureTestingModule({ imports: [ScrollSequence] });
    const fixture = TestBed.createComponent(ScrollSequence);
    await fixture.whenStable();
    return fixture;
  }

  function scrollTo(progress: number): void {
    sectionTop = -progress * SCROLLABLE;
    window.dispatchEvent(new Event('scroll'));
    rafQueue.splice(0).forEach((cb) => cb(0));
  }

  beforeEach(() => {
    FakeImage.all = [];
    rafQueue = [];
    sectionTop = 0;
    drawImage = vi.fn();
    clearRect = vi.fn();
    vi.stubGlobal('Image', FakeImage);
    vi.stubGlobal('requestAnimationFrame', (cb: FrameRequestCallback) => rafQueue.push(cb));
    vi.stubGlobal('cancelAnimationFrame', vi.fn());
    vi.spyOn(HTMLCanvasElement.prototype, 'getContext').mockReturnValue({
      drawImage,
      clearRect,
    } as unknown as CanvasRenderingContext2D);
    vi.spyOn(HTMLElement.prototype, 'getBoundingClientRect').mockImplementation(
      () => ({ top: sectionTop, height: VIEWPORT + SCROLLABLE }) as DOMRect,
    );
    mockReducedMotion(false);
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.restoreAllMocks();
    delete (window as { matchMedia?: unknown }).matchMedia;
  });

  it('requests all the frames', async () => {
    await render();

    expect(FakeImage.all.length).toBe(FRAME_COUNT);
    expect(FakeImage.all[0].src).toBe('/scroll/frame-0001.webp');
    expect(FakeImage.all[FRAME_COUNT - 1].src).toBe('/scroll/frame-0190.webp');
  });

  it('draws the first frame when it loads', async () => {
    await render();
    FakeImage.load(0);

    expect(lastDrawn()).toBe(framePath(0));
  });

  it('draws the frame that matches the scroll position', async () => {
    await render();
    FakeImage.loadAll();

    scrollTo(0.5);
    expect(lastDrawn()).toBe(framePath(95));

    scrollTo(1);
    expect(lastDrawn()).toBe(framePath(189));

    scrollTo(0);
    expect(lastDrawn()).toBe(framePath(0));
  });

  it('starts at the top of the page: first frame on load, moves from the first scroll', async () => {
    await render(); // section top = 0, i.e. the page has just loaded
    FakeImage.loadAll();
    expect(lastDrawn()).toBe(framePath(0));

    scrollTo(0.02);
    expect(lastDrawn()).toBe(framePath(4));
  });

  it('erases the previous frame before drawing (frames are transparent)', async () => {
    await render();
    FakeImage.loadAll();
    scrollTo(0.5);

    expect(clearRect).toHaveBeenCalledTimes(drawImage.mock.calls.length);
    expect(clearRect.mock.invocationCallOrder.at(-1)).toBeLessThan(drawImage.mock.invocationCallOrder.at(-1)!);
  });

  it('draws the closest loaded frame when the target is not loaded yet', async () => {
    await render();
    FakeImage.load(0);
    FakeImage.load(90);

    scrollTo(0.5); // target 95, closest loaded is 90
    expect(lastDrawn()).toBe(framePath(90));

    FakeImage.load(95);
    expect(lastDrawn()).toBe(framePath(95));
  });

  it('with reduced motion only shows the last frame and ignores scroll', async () => {
    mockReducedMotion(true);
    await render();

    expect(FakeImage.all.map((i) => i.src)).toEqual([framePath(FRAME_COUNT - 1)]);
    FakeImage.loadAll();
    scrollTo(0.5);

    expect(drawnSrcs()).toEqual([framePath(FRAME_COUNT - 1)]);
  });

  it('hides only the wallet canvas from screen readers, not the section', async () => {
    const fixture = await render();
    const el = fixture.nativeElement as HTMLElement;

    expect(el.querySelector('canvas')?.getAttribute('aria-hidden')).toBe('true');
    expect(el.querySelector('section')?.hasAttribute('aria-hidden')).toBe(false);
  });

  describe('2 second delay (spec 008)', () => {
    /** The real setTimeout is kept; the test grabs the wallet timer to run it by hand. */
    function walletTimer(spy: ReturnType<typeof vi.spyOn>) {
      const call = spy.mock.calls.find((c: unknown[]) => c[1] === WALLET_DELAY_MS);
      expect(call).toBeDefined();
      return { run: call![0] as () => void, id: spy.mock.results[spy.mock.calls.indexOf(call!)].value };
    }

    it('shows the wallet only when the delay ends, while frames load from the start', async () => {
      const setTimeoutSpy = vi.spyOn(globalThis, 'setTimeout');
      const fixture = await render();
      const canvas = (fixture.nativeElement as HTMLElement).querySelector('canvas')!;

      expect(WALLET_DELAY_MS).toBe(2000);
      expect(canvas.classList).not.toContain('is-ready');
      expect(FakeImage.all.length).toBe(FRAME_COUNT);

      walletTimer(setTimeoutSpy).run();
      await fixture.whenStable();
      expect(canvas.classList).toContain('is-ready');
    });

    it('cancels the delay when destroyed', async () => {
      const setTimeoutSpy = vi.spyOn(globalThis, 'setTimeout');
      const clearTimeoutSpy = vi.spyOn(globalThis, 'clearTimeout');
      const fixture = await render();
      const { id } = walletTimer(setTimeoutSpy);

      fixture.destroy();
      expect(clearTimeoutSpy).toHaveBeenCalledWith(id);
    });
  });

  it('shows projected content in the sticky stage, behind the wallet', async () => {
    @Component({
      imports: [ScrollSequence],
      template: '<app-scroll-sequence><h1 class="title">FINTRACK</h1></app-scroll-sequence>',
    })
    class Host {}
    TestBed.configureTestingModule({ imports: [Host] });
    const fixture = TestBed.createComponent(Host);
    await fixture.whenStable();
    const stage = (fixture.nativeElement as HTMLElement).querySelector('.stage')!;

    expect(Array.from(stage.children).map((c) => c.tagName)).toEqual(['CANVAS', 'H1']);
  });

  it('does nothing without a 2D context', async () => {
    vi.mocked(HTMLCanvasElement.prototype.getContext).mockReturnValue(null);
    await render();

    expect(FakeImage.all.length).toBe(0);
    expect(() => scrollTo(0.5)).not.toThrow();
  });

  it('cancels a pending frame on destroy', async () => {
    const fixture = await render();
    window.dispatchEvent(new Event('scroll'));
    fixture.destroy();

    expect(cancelAnimationFrame).toHaveBeenCalled();
  });
});
