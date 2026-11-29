# React customer banking portal

Vite + React + TypeScript customer-facing demo. Keycloak handles sign-in with
Authorization Code Flow and PKCE (S256). The authenticated view is intentionally
a presentation shell with sample balances and actions; it does not execute money
movement or read real customer data.

Run:
```bash
npm install
npm run dev
```
Open http://localhost:5173. Start the Keycloak service and create a user in the
`onestopbank` realm. The customer client defaults to the `CUSTOMER` realm role.

Production follow-up: add protected API integration with token refresh, account
ownership checks on the server, accessible transfer forms with confirmation,
transaction history from the ledger read model, CSP, and security testing.
