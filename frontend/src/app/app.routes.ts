import { Routes } from '@angular/router';

import { adminGuard } from './core/auth/admin.guard';
import { authGuard, guestGuard } from './core/auth/auth.guard';
import { AppShell } from './layout/app-shell/app-shell';
import { AccountPage } from './pages/account/account.page';
import { AdminUsersPage } from './pages/admin-users/admin-users.page';
import { AssistantPage } from './pages/assistant/assistant.page';
import { DashboardPage } from './pages/dashboard/dashboard.page';
import { HomePage } from './pages/home/home.page';
import { LoginPage } from './pages/login/login.page';
import { SignupPage } from './pages/signup/signup.page';
import { TransactionsPage } from './pages/transactions/transactions.page';
import { WalletsPage } from './pages/wallets/wallets.page';

export const routes: Routes = [
  { path: '', component: HomePage, title: 'fintrack' },
  { path: 'login', component: LoginPage, canActivate: [guestGuard], title: 'Log in · fintrack' },
  { path: 'signup', component: SignupPage, canActivate: [guestGuard], title: 'Sign up · fintrack' },
  { path: 'wallets', component: WalletsPage, canActivate: [authGuard], title: 'Wallets · fintrack' },
  { path: 'account', component: AccountPage, canActivate: [authGuard], title: 'Account · fintrack' },
  {
    path: 'admin/users',
    component: AdminUsersPage,
    canActivate: [authGuard, adminGuard],
    title: 'Admin · fintrack',
  },
  // Finance pages (spec 005), inside their own layout.
  {
    path: '',
    component: AppShell,
    canActivate: [authGuard],
    children: [
      { path: 'dashboard', component: DashboardPage, title: 'Dashboard · fintrack' },
      { path: 'incomes', component: TransactionsPage, data: { type: 'INCOME' }, title: 'Ingresos · fintrack' },
      { path: 'expenses', component: TransactionsPage, data: { type: 'EXPENSE' }, title: 'Gastos · fintrack' },
      { path: 'assistant', component: AssistantPage, title: 'Asistente · fintrack' },
    ],
  },
  { path: '**', redirectTo: '' },
];
