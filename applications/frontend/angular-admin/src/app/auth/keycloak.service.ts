import { Injectable } from '@angular/core';
import Keycloak from 'keycloak-js';

@Injectable({ providedIn: 'root' })
export class KeycloakService {
  private readonly client = new Keycloak({
    url: 'http://localhost:8180',
    realm: 'onestopbank',
    clientId: 'onestopbank-angular-admin'
  });

  private initialized = false;

  async init(): Promise<boolean> {
    if (this.initialized) return this.client.authenticated ?? false;
    const authenticated = await this.client.init({
      onLoad: 'check-sso',
      pkceMethod: 'S256',
      checkLoginIframe: false
    });
    this.initialized = true;
    return authenticated;
  }

  login(): Promise<void> {
    return this.client.login({ redirectUri: window.location.origin });
  }

  logout(): Promise<void> {
    return this.client.logout({ redirectUri: window.location.origin });
  }

  get authenticated(): boolean { return this.client.authenticated ?? false; }
  get username(): string { return this.client.tokenParsed?.['preferred_username'] as string ?? 'Operator'; }
  hasRole(role: string): boolean { return this.client.hasRealmRole(role); }

  async getAccessToken(): Promise<string | undefined> {
    if (!this.client.authenticated) return undefined;
    await this.client.updateToken(30);
    return this.client.token;
  }
}
