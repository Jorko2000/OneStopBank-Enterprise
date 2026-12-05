import Keycloak from 'keycloak-js';

const keycloakHost = window.location.hostname || 'localhost';
const keycloakProtocol = window.location.protocol === 'https:' ? 'https:' : 'http:';

const keycloak = new Keycloak({
  // Use the same host as the browser so localhost and LAN previews both resolve.
  url: `${keycloakProtocol}//${keycloakHost}:8180`,
  realm: 'onestopbank',
  clientId: 'onestopbank-react-customer'
});

let initialization: Promise<boolean> | undefined;

export function initializeIdentity(): Promise<boolean> {
  if (!initialization) {
    initialization = keycloak.init({
      onLoad: 'check-sso',
      pkceMethod: 'S256',
      checkLoginIframe: false
    }).catch((error: unknown) => {
      // Allow the user to retry after Keycloak is started or becomes reachable.
      initialization = undefined;
      throw error;
    });
  }
  return initialization;
}

export const identity = {
  get authenticated(): boolean { return keycloak.authenticated ?? false; },
  get username(): string { return (keycloak.tokenParsed?.['preferred_username'] as string | undefined) ?? 'Customer'; },
  async login(): Promise<void> {
    await initializeIdentity();
    await keycloak.login({ redirectUri: window.location.origin });
  },
  logout: () => keycloak.logout({ redirectUri: window.location.origin }),
  async accessToken(): Promise<string | undefined> {
    if (!keycloak.authenticated) return undefined;
    await keycloak.updateToken(30);
    return keycloak.token;
  }
};
