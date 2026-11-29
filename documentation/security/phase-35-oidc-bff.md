# Phase 35 — Shared OIDC authentication at the Banking BFF

## Delivered

- BFF verifies signed JWT access tokens using Keycloak's remote JWKS via `jose`.
- Verification enforces issuer and audience and relies on `jwtVerify` to validate signature and token time claims.
- Protected session and transfer-validation endpoints; unauthenticated calls return 401.
- Example operations endpoint enforces `ADMINISTRATOR` or `COMPLIANCE_OFFICER` realm roles.
- JavaScript ES2022 customer frontend now uses `keycloak-js` with Authorization Code + PKCE (S256), token refresh, sign-in and sign-out controls.
- JavaScript API client attaches short-lived bearer tokens in memory; it does not persist tokens in localStorage.
- Public liveness/readiness probes remain accessible without a token.

## Required Keycloak setup

1. Create a public OIDC client named `onestopbank-javascript-customer` in realm `onestopbank`.
2. Enable Standard Flow and PKCE method S256. Configure the Vite origin (normally `http://localhost:5173`) as a valid redirect URI and web origin.
3. Configure the access token audience mapper so the BFF audience is `onestopbank-bff`.
4. Set `OIDC_ISSUER` to the exact realm issuer and `OIDC_AUDIENCE=onestopbank-bff` in the BFF environment.
5. Set `VITE_OIDC_URL`, `VITE_OIDC_REALM`, `VITE_OIDC_CLIENT_ID` and `VITE_BANKING_BFF_URL` in the frontend environment as needed.

## API behavior

- `GET /health/live`: public liveness probe.
- `GET /health/ready`: public demo readiness response; dependencies are not probed yet.
- `GET /api/v1/session`: bearer token required; returns subject, username and realm roles.
- `POST /api/v1/transfers/validate`: bearer token required; validates transfer shape only and never executes a payment.
- `GET /api/v1/operations/ping`: bearer token plus `ADMINISTRATOR` or `COMPLIANCE_OFFICER` realm role.

## Important security notes

- Do not expose the BFF on an untrusted network until TLS, secret/config management, rate limits, audit policy and production Keycloak settings are in place.
- Configure the BFF audience explicitly in Keycloak; do not weaken audience verification to make a token pass.
- Role names must match the realm role assignments in the deployed Keycloak realm.
- The JavaScript application uses a separate public client. The React and Angular applications retain their existing clients and should call the same BFF contract with their own access tokens once their routes are migrated.
- This phase does not claim that every Java microservice is protected by the BFF. Each service must independently validate tokens or be reachable only through a trusted authenticated gateway.
