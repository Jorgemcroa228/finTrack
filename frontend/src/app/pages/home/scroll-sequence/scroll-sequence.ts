import { Component, ElementRef, OnDestroy, afterNextRender, viewChild } from '@angular/core';

import { FRAME_COUNT, frameForProgress, framePath, scrollProgress } from './frames';

/**
 * Wallet animation scrubbed by scroll. The section lies on top of the sky band
 * (from the top of the page, so it runs from the first scroll) and the canvas
 * sticks to the screen while the frame follows the scroll position.
 */
@Component({
  selector: 'app-scroll-sequence',
  templateUrl: './scroll-sequence.html',
  styleUrl: './scroll-sequence.css',
  host: {
    '(window:scroll)': 'requestDraw()',
    '(window:resize)': 'requestDraw()',
  },
})
export class ScrollSequence implements OnDestroy {
  private readonly section = viewChild.required<ElementRef<HTMLElement>>('section');
  private readonly canvas = viewChild.required<ElementRef<HTMLCanvasElement>>('canvas');

  private ctx: CanvasRenderingContext2D | null = null;
  private readonly frames: HTMLImageElement[] = [];
  private readonly loaded: boolean[] = new Array(FRAME_COUNT).fill(false);
  private drawnIndex = -1;
  private targetIndex = 0;
  private rafId: number | null = null;
  private reducedMotion = false;

  constructor() {
    afterNextRender(() => this.start());
  }

  ngOnDestroy(): void {
    if (this.rafId !== null) {
      cancelAnimationFrame(this.rafId);
      this.rafId = null;
    }
  }

  protected requestDraw(): void {
    if (!this.ctx || this.reducedMotion || this.rafId !== null) {
      return;
    }
    this.rafId = requestAnimationFrame(() => {
      this.rafId = null;
      this.update();
    });
  }

  private start(): void {
    this.ctx = this.canvas().nativeElement.getContext('2d');
    if (!this.ctx) {
      return;
    }
    this.reducedMotion = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false;
    this.targetIndex = this.reducedMotion ? FRAME_COUNT - 1 : this.currentIndex();

    // Reduced motion only needs the last frame.
    const indexes = this.reducedMotion ? [FRAME_COUNT - 1] : Array.from({ length: FRAME_COUNT }, (_, i) => i);
    for (const i of indexes) {
      const img = new Image();
      img.onload = () => {
        this.loaded[i] = true;
        this.draw();
      };
      img.src = framePath(i);
      this.frames[i] = img;
    }
  }

  private currentIndex(): number {
    const rect = this.section().nativeElement.getBoundingClientRect();
    return frameForProgress(scrollProgress(rect.top, rect.height, window.innerHeight));
  }

  private update(): void {
    this.targetIndex = this.currentIndex();
    this.draw();
  }

  /** Draws the target frame, or the closest one already loaded. */
  private draw(): void {
    const index = this.closestLoaded(this.targetIndex);
    if (!this.ctx || index === -1 || index === this.drawnIndex) {
      return;
    }
    const canvas = this.canvas().nativeElement;
    // Frames are transparent, so the previous one must be erased first.
    this.ctx.clearRect(0, 0, canvas.width, canvas.height);
    this.ctx.drawImage(this.frames[index], 0, 0, canvas.width, canvas.height);
    this.drawnIndex = index;
  }

  private closestLoaded(target: number): number {
    for (let d = 0; d < FRAME_COUNT; d++) {
      if (this.loaded[target - d]) return target - d;
      if (this.loaded[target + d]) return target + d;
    }
    return -1;
  }
}
