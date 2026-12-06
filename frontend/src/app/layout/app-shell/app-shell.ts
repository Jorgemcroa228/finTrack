import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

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
  protected readonly links = [
    { path: '/dashboard', label: 'Dashboard' },
    { path: '/incomes', label: 'Ingresos' },
    { path: '/expenses', label: 'Gastos' },
    { path: '/assistant', label: 'Asistente' },
    { path: '/wallets', label: 'Billeteras' },
    { path: '/account', label: 'Cuenta' },
  ];
}
