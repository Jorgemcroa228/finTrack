import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthService } from './auth.service';

/** Only with a session; otherwise to /login. */
export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.getToken() ? true : inject(Router).createUrlTree(['/login']);
};

/** Only without a session (login, signup); otherwise to /wallets. */
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.getToken() ? inject(Router).createUrlTree(['/wallets']) : true;
};
