import { Routes } from '@angular/router';

import { adminGuard } from './core/auth/admin.guard';
import { authGuard, guestGuard } from './core/auth/auth.guard';
import { AccountPage } from './pages/account/account.page';
import { AdminUsersPage } from './pages/admin-users/admin-users.page';
import { HomePage } from './pages/home/home.page';
import { LoginPage } from './pages/login/login.page';
import { SignupPage } from './pages/signup/signup.page';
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
  { path: '**', redirectTo: '' },
];
