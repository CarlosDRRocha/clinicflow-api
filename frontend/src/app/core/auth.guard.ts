import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = async () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (!auth.autenticado) return router.createUrlTree(['/login']);
  if (!auth.me()) {
    const me = await auth.carregarMe();
    if (!me) return router.createUrlTree(['/login']);
  }
  return true;
};
