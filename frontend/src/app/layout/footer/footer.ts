import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';

import { AuthService } from '../../core/auth/auth.service';

/** Common footer of every page (spec 007): what FinTrack is and where to go. */
@Component({
  selector: 'app-footer',
  imports: [RouterLink],
  templateUrl: './footer.html',
  styleUrl: './footer.css',
})
export class Footer {
  protected readonly isLoggedIn = inject(AuthService).isLoggedIn;
  protected readonly year = new Date().getFullYear();

  protected readonly guestLinks = [
    { path: '/', label: 'Inicio' },
    { path: '/login', label: 'Log in' },
    { path: '/signup', label: 'Sign up' },
  ];
  protected readonly userLinks = [
    { path: '/dashboard', label: 'Dashboard' },
    { path: '/incomes', label: 'Ingresos' },
    { path: '/expenses', label: 'Gastos' },
    { path: '/assistant', label: 'Asistente' },
    { path: '/wallets', label: 'Billeteras' },
    { path: '/account', label: 'Cuenta' },
  ];
  protected readonly features = [
    'Registra ingresos y gastos por categoría',
    'Consulta tu balance en el dashboard',
    'Pregúntale a tu asistente con IA',
  ];
}
