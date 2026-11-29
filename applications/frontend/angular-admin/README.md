# Angular operations console

Angular standalone application for bank operators and administrators.
Authentication is delegated to Keycloak using OpenID Connect Authorization Code
Flow with PKCE (S256). The route guard requires `BANK_OPERATOR` or
`ADMINISTRATOR` realm roles. The dashboard figures are illustrative only.

Run:
```bash
npm install
npm start
```
Open http://localhost:4200. Start Keycloak with `docker compose up -d keycloak postgres`.
Create a user in the `onestopbank` realm and assign `BANK_OPERATOR` or
`ADMINISTRATOR` under Realm roles. No default user is provisioned.

Before production: move Keycloak settings to environment-based configuration,
add API interceptors with refreshed bearer tokens, enforce authorization on every
backend endpoint, implement audit-aware operator workflows, and remove sample metrics.
