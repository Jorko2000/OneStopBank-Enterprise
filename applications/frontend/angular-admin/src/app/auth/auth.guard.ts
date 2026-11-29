import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { KeycloakService } from './keycloak.service';

export const authenticatedGuard: CanActivateFn = async () => {
  const auth = inject(KeycloakService);
  const router = inject(Router);
  const authenticated = await auth.init();
  return authenticated ? true : router.parseUrl('/login');
};

export const operatorGuard: CanActivateFn = async () => {
  const auth = inject(KeycloakService);
  const router = inject(Router);
  const authenticated = await auth.init();
  return authenticated && (auth.hasRole('BANK_OPERATOR') || auth.hasRole('ADMINISTRATOR') || auth.hasRole('RISK_ANALYST') || auth.hasRole('COMPLIANCE_OFFICER'))
    ? true : router.parseUrl('/forbidden');
};

export const complianceGuard: CanActivateFn = async () => {
  const auth = inject(KeycloakService);
  const router = inject(Router);
  const authenticated = await auth.init();
  return authenticated && (auth.hasRole('COMPLIANCE_OFFICER') || auth.hasRole('ADMINISTRATOR'))
    ? true : router.parseUrl('/forbidden');
};
