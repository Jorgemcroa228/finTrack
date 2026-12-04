import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthService } from './auth.service';

/** Only for ADMIN; otherwise to /. Visual convenience only: the backend is what really protects /api/admin. */
export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.getToken() && auth.isAdmin() ? true : inject(Router).createUrlTree(['/']);
};
