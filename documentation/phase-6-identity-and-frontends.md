# Phase 6 — Identity and frontend foundations

## Delivered
- Keycloak 26 local identity provider with imported `onestopbank` realm.
- Browser clients for Angular operations and React customer portal.
- Authorization Code Flow with PKCE S256; implicit flow and direct grants disabled.
- Realm roles: CUSTOMER, BANK_OPERATOR, RISK_ANALYST, COMPLIANCE_OFFICER, ADMINISTRATOR.
- Angular standalone operations console with authenticated/operator route guards.
- React + TypeScript customer portal with sign-in state and responsive account overview.
- Local development configuration and setup documentation.

## Local startup
1. Copy `.env.example` to `.env` and replace every placeholder password.
2. Start infrastructure: `docker compose up -d postgres keycloak`.
3. Wait for Keycloak, then open `http://localhost:8180`.
4. Sign in to the Keycloak admin console using the bootstrap credentials from `.env`.
5. Select realm `onestopbank`, create a development user, set a password and assign roles:
   - `CUSTOMER` for the React portal.
   - `BANK_OPERATOR` or `ADMINISTRATOR` for the Angular operations console.
6. In one terminal:
   `cd applications/frontend/angular-admin && npm install && npm start`
   Open `http://localhost:4200`.
7. In another terminal:
   `cd applications/frontend/react-customer && npm install && npm run dev`
   Open `http://localhost:5173`.

## Security boundaries and limitations
- The frontend role guards improve navigation but are not authorization controls. Every API must independently validate issuer, audience, signature, expiry, scopes/roles, and customer ownership.
- Local Keycloak runs in development mode over HTTP and shares the existing local PostgreSQL container. Do not expose it to the public internet.
- Browser clients are public clients and contain no client secret. Backend service identities require separate confidential clients or workload identity.
- Angular and React dashboards currently show illustrative sample data. No live account, transaction, transfer, or customer APIs are connected.
- Token accessors are included as foundations; production API interceptors, backend JWT validation, refresh failure handling, CSP, and end-to-end tests remain to be completed.
- Realm import is applied when Keycloak first initializes its data directory. If an existing Keycloak database is already initialized, import the realm manually or reset only the local development Keycloak data after backing up anything needed.
