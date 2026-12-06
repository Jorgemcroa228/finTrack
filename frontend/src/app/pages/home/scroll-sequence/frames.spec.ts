import { FRAME_COUNT, frameForProgress, framePath, scrollProgress } from './frames';

describe('frames', () => {
  it('builds the frame paths with four digits', () => {
    expect(framePath(0)).toBe('/scroll/frame-0001.webp');
    expect(framePath(189)).toBe('/scroll/frame-0190.webp');
  });

  it('maps progress to a frame index', () => {
    expect(FRAME_COUNT).toBe(190);
    expect(frameForProgress(0)).toBe(0);
    expect(frameForProgress(1)).toBe(189);
    expect(frameForProgress(0.5)).toBe(95);
  });

  it('clamps progress outside 0..1', () => {
    expect(frameForProgress(-0.3)).toBe(0);
    expect(frameForProgress(1.7)).toBe(189);
  });

  it('computes the scroll progress through a section', () => {
    // Section 4000px tall in a 1000px window: 3000px of scroll.
    expect(scrollProgress(200, 4000, 1000)).toBe(0); // not reached yet
    expect(scrollProgress(0, 4000, 1000)).toBe(0);
    expect(scrollProgress(-1500, 4000, 1000)).toBe(0.5);
    expect(scrollProgress(-3000, 4000, 1000)).toBe(1);
    expect(scrollProgress(-5000, 4000, 1000)).toBe(1); // already passed
  });

  it('is 0 when the section is not taller than the window', () => {
    expect(scrollProgress(-100, 800, 1000)).toBe(0);
  });
});
