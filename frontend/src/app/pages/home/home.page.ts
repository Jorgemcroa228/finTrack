import { Component, ElementRef, afterNextRender, inject, signal, viewChild } from '@angular/core';
import { gsap } from 'gsap';

import { ApiService } from '../../core/api.service';
import { ScrollSequence } from './scroll-sequence/scroll-sequence';

@Component({
  selector: 'app-home-page',
  imports: [ScrollSequence],
  templateUrl: './home.page.html',
  styleUrl: './home.page.css',
})
export class HomePage {
  private readonly api = inject(ApiService);
  private readonly title = viewChild.required<ElementRef<HTMLElement>>('title');

  protected readonly apiStatus = signal('...');

  constructor() {
    this.api.getSunny().subscribe({
      next: (res) => this.apiStatus.set(res.status),
      error: () => this.apiStatus.set('error'),
    });

    afterNextRender(() => this.animateTitle());
  }

  private animateTitle(): void {
    const reducedMotion = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ?? false;
    if (reducedMotion) {
      return;
    }
    gsap.from(this.title().nativeElement, { opacity: 0, y: 12, duration: 0.4, ease: 'power2.out' });
  }
}
