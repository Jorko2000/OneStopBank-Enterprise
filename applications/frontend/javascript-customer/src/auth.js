import Keycloak from 'keycloak-js';

const keycloak = new Keycloak({
  url: import.meta.env.VITE_OIDC_URL || 'http://localhost:8180',
  realm: import.meta.env.VITE_OIDC_REALM || 'onestopbank',
  clientId: import.meta.env.VITE_OIDC_CLIENT_ID || 'onestopbank-javascript-customer'
});

let initPromise;
export const identity = {
  get authenticated() { return keycloak.authenticated === true; },
  get username() { return keycloak.tokenParsed?.preferred_username || 'Customer'; },
  initialize() {
    initPromise ??= keycloak.init({ onLoad: 'check-sso', pkceMethod: 'S256', checkLoginIframe: false });
    return initPromise;
  },
  login() { return keycloak.login({ redirectUri: window.location.origin }); },
  logout() { return keycloak.logout({ redirectUri: window.location.origin }); },
  async accessToken() {
    if (!keycloak.authenticated) return undefined;
    await keycloak.updateToken(30);
    return keycloak.token;
  }
};
