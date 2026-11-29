# OneStopBank JavaScript Customer Experience

A standalone **JavaScript ES2022** customer-facing banking demo that complements (rather than replaces) the React/TypeScript customer portal and Angular operations console.

## Technology

- Vanilla JavaScript ES modules (no TypeScript compilation in this application)
- Modern browser APIs: Fetch, FormData, AbortSignal timeout, Intl.NumberFormat, DOM APIs
- Vite for local development and production bundling
- Node.js built-in test runner (`node:test`)
- Keycloak OIDC login using `keycloak-js` and Authorization Code + PKCE (S256)
- Bearer-token API client for the shared Banking BFF
- Shared BFF contract: public `GET /health/live`, protected `GET /api/v1/session`, and protected `POST /api/v1/transfers/validate`

## Run

```bash
npm install
npm run dev
```

Open the Vite URL shown in the terminal (normally `http://localhost:5173`). Start the Node BFF separately on port 8091 and configure its `OIDC_ISSUER` and `OIDC_AUDIENCE` using `applications/backend/node/banking-bff/.env.example`. Configure the Keycloak public client `onestopbank-javascript-customer` with Standard Flow and PKCE S256. Override the frontend settings with `VITE_BANKING_BFF_URL`, `VITE_OIDC_URL`, `VITE_OIDC_REALM` and `VITE_OIDC_CLIENT_ID` if needed. The BFF rejects protected requests when OIDC configuration is absent.

```bash
cd ../../backend/node/banking-bff
npm install
npm run dev
```

Run JavaScript unit tests:

```bash
cd applications/frontend/javascript-customer
npm test
```

Create a production bundle with `npm run build`.

## Design and safety notes

- This is a portfolio demonstration with illustrative account balances and transactions.
- Transfer form validation is client-side UX only; the BFF validates again.
- The BFF endpoint validates transfer data only. It does not submit a transaction, debit an account or move funds.
- The page constructs user-visible content with DOM `textContent`/nodes rather than injecting untrusted strings as HTML.
- Access tokens are refreshed through the Keycloak adapter and held in memory; they are not stored in localStorage by this application.
- The transfer endpoint remains validation-only. Authentication does not imply payment execution or authorization to access arbitrary accounts.
