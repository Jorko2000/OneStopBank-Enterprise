import Keycloak from 'keycloak-js';

const keycloak = new Keycloak({
  url: 'http://localhost:8180',
  realm: 'onestopbank',
  clientId: 'onestopbank-react-customer'
});

let initialization: Promise<boolean> | undefined;

export function initializeIdentity(): Promise<boolean> {
  initialization ??= keycloak.init({
    onLoad: 'check-sso',
    pkceMethod: 'S256',
    checkLoginIframe: false
  });
  return initialization;
}

export const identity = {
  get authenticated(): boolean { return keycloak.authenticated ?? false; },
  get username(): string { return (keycloak.tokenParsed?.['preferred_username'] as string | undefined) ?? 'Customer'; },
  login: () => keycloak.login({ redirectUri: window.location.origin }),
  logout: () => keycloak.logout({ redirectUri: window.location.origin }),
  async accessToken(): Promise<string | undefined> {
    if (!keycloak.authenticated) return undefined;
    await keycloak.updateToken(30);
    return keycloak.token;
  }
};
