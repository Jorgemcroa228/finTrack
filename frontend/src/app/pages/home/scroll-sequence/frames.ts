/**
 * Number of frames in public/scroll (frame-0001.webp … frame-0190.webp):
 * the wallet with the green backdrop removed (transparent WebP).
 */
export const FRAME_COUNT = 190;

const clamp = (value: number, min: number, max: number) => Math.min(max, Math.max(min, value));

/** URL of a frame by zero-based index: 0 → /scroll/frame-0001.webp. */
export function framePath(index: number): string {
  return `/scroll/frame-${String(index + 1).padStart(4, '0')}.webp`;
}

/** Zero-based frame index for a scroll progress between 0 and 1. */
export function frameForProgress(progress: number, count = FRAME_COUNT): number {
  return Math.round(clamp(progress, 0, 1) * (count - 1));
}

/**
 * How much of a section has been scrolled through, from 0 to 1.
 * `top` and `height` come from the section's getBoundingClientRect().
 */
export function scrollProgress(top: number, height: number, viewport: number): number {
  const distance = height - viewport;
  if (distance <= 0) {
    return 0;
  }
  return clamp(-top / distance, 0, 1);
}
