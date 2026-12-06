import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink } from '@angular/router';
import { filter, map } from 'rxjs';

import { AuthService } from '../../core/auth/auth.service';

/** Scroll distance (px) after which the navbar appears. */
export const SHOW_AFTER_PX = 300;

/** On the home page the navbar appears later, once most of the sky has passed. */
export const HOME_SHOW_AFTER_PX = 1100;

/** Pages where the navbar is visible from the top, without scrolling (spec 006). */
export const ALWAYS_VISIBLE_PATHS = ['/login', '/signup'];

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
  private readonly path = toSignal(
    this.router.events.pipe(
      filter((event) => event instanceof NavigationEnd),
      map(() => this.currentPath()),
    ),
    { initialValue: this.currentPath() },
  );
  private readonly threshold = computed(() => (this.path() === '/' ? HOME_SHOW_AFTER_PX : SHOW_AFTER_PX));
  protected readonly visible = computed(
    () => ALWAYS_VISIBLE_PATHS.includes(this.path()) || this.scrollY() >= this.threshold(),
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

  private currentPath(): string {
    return this.router.url.split(/[?#]/)[0];
  }
}
