import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Role } from './account.api';
import { Session } from './session';

/**
 * Guards only improve navigation. The services check every request themselves, because code in the browser
 * can be changed.
 */
export const signedInGuard: CanActivateFn = (_route, state) => {
  if (inject(Session).signedIn()) {
    return true;
  }
  return inject(Router).createUrlTree(['/sign-in'], { queryParams: { returnUrl: state.url } });
};

export function roleGuard(role: Role): CanActivateFn {
  return (route, state) => {
    const session = inject(Session);
    if (!session.signedIn()) {
      return signedInGuard(route, state);
    }
    return session.hasRole(role) || inject(Router).createUrlTree(['/']);
  };
}
