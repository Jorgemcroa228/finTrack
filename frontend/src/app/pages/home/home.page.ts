import { Component, DestroyRef, ElementRef, afterNextRender, inject, signal, viewChild } from '@angular/core';

import { ScrollSequence } from './scroll-sequence/scroll-sequence';

@Component({
  selector: 'app-home-page',
  imports: [ScrollSequence],
  templateUrl: './home.page.html',
  styleUrl: './home.page.css',
})
export class HomePage {
  private readonly tagline = viewChild.required<ElementRef<HTMLElement>>('tagline');

  /** True once the tagline has reached the screen; it then slides in from the right (spec 007). */
  protected readonly visible = signal(false);

  constructor() {
    const destroyRef = inject(DestroyRef);
    afterNextRender(() => {
      const reducedMotion = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false;
      if (reducedMotion || typeof IntersectionObserver === 'undefined') {
        this.visible.set(true);
        return;
      }
      const observer = new IntersectionObserver(
        (entries) => {
          if (entries.some((entry) => entry.isIntersecting)) {
            this.visible.set(true);
            observer.disconnect(); // only once
          }
        },
        { threshold: 0.3 },
      );
      observer.observe(this.tagline().nativeElement);
      destroyRef.onDestroy(() => observer.disconnect());
    });
  }
}
