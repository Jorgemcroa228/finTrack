import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { AuthService } from '../../core/auth/auth.service';
import { currentPathSignal } from '../../core/routing/current-path';

/** Only page where the navbar waits for the scroll: it appears once most of the sky has passed. */
export const HOME_PATH = '/';
export const HOME_SHOW_AFTER_PX = 1100;

@Component({
  selector: 'app-navbar',
  imports: [RouterLink],
  templateUrl: './navbar.html',
  styleUrl: './navbar.css',
  host: { '(window:scroll)': 'onScroll()' },
})
export class Navbar {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly user = this.auth.currentUser;
  protected readonly isAdmin = this.auth.isAdmin;

  private readonly scrollY = signal(0);
  private readonly path = currentPathSignal();
  /** Visible from the top on every page except home (spec 009). */
  protected readonly visible = computed(
    () => this.path() !== HOME_PATH || this.scrollY() >= HOME_SHOW_AFTER_PX,
  );

  constructor() {
    // The page may already be scrolled when it loads (e.g. after a reload).
    this.onScroll();
  }

  protected onScroll(): void {
    this.scrollY.set(window.scrollY);
  }

  protected logout(): void {
    this.auth.logout();
    this.router.navigateByUrl('/');
  }
}
