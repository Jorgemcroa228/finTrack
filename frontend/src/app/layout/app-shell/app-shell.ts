import { Component, computed } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

import { currentPathSignal } from '../../core/routing/current-path';

/** Finance pages where the site navbar is shown from the top (spec 009). */
export const NAVBAR_PATHS = ['/assistant'];

/**
 * Layout of the finance pages (spec 005), with its own menu so the existing
 * navbar is untouched. The sky band is only on the home page.
 */
@Component({
  selector: 'app-app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app-shell.html',
  styleUrl: './app-shell.css',
})
export class AppShell {
  private readonly path = currentPathSignal();
  /** Leave room for the fixed site navbar on these pages. */
  protected readonly hasNavbar = computed(() => NAVBAR_PATHS.includes(this.path()));

  protected readonly links = [
    { path: '/dashboard', label: 'Dashboard' },
    { path: '/incomes', label: 'Ingresos' },
    { path: '/expenses', label: 'Gastos' },
    { path: '/assistant', label: 'Asistente' },
    { path: '/wallets', label: 'Billeteras' },
    { path: '/account', label: 'Cuenta' },
  ];
}
