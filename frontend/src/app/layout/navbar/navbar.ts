import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { AuthService } from '../../core/auth/auth.service';

/** Scroll distance (px) after which the navbar appears. */
export const SHOW_AFTER_PX = 300;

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
  protected readonly visible = signal(false);

  constructor() {
    // The page may already be scrolled when it loads (e.g. after a reload).
    this.onScroll();
  }

  protected onScroll(): void {
    this.visible.set(window.scrollY >= SHOW_AFTER_PX);
  }

  protected logout(): void {
    this.auth.logout();
    this.router.navigateByUrl('/');
  }
}
