# Phase 72 — Frontend completion and customer/operator experience

## Scope delivered

Phase 72 completes the portfolio-facing frontend layer by tightening the customer portal's core account and payment workflows and documenting the administrative application surface already present in Angular.

### React customer portal

The customer application now includes:
- Secure sign-in entry point using the existing Keycloak OIDC/PKCE integration.
- Authenticated account overview with per-account currency and balance display.
- Manual dashboard refresh that reloads accounts and the currently selected account history.
- Transfer request form with positive amount validation, source-account selection and a generated idempotency key in the API client.
- Recent activity search across reference, transaction ID and status.
- Direction filters for all activity, credits and debits.
- CSV export of the currently displayed transaction rows, with CSV field quoting/escaping.
- In-page navigation between accounts, transfers and activity.
- Responsive layouts and accessible labels for search/filter controls.
- Existing live event connection and session sign-out behavior retained.

The CSV export contains only the rows currently returned by the existing history API (currently page 0, size 10). It is not a complete account statement export. A server-side export endpoint and pagination UI are future improvements if full statements are required.

### Angular operations console

The existing Angular console provides the operator-facing surface for:
- Operations overview and risk review queue.
- Risk case investigation and analyst rationale.
- Risk analytics and score distribution.
- Approved transfer recovery.
- Operations audit trail.
- Payment Control Center, transaction network and fraud intelligence routes.
- Compliance route guarded by the compliance role.

Phase 72 retains the existing route guards and service boundaries. Backend authorization remains authoritative; hiding a frontend link is not a security boundary.

## Frontend route and workflow map

| Application | Surface | Main capability |
|---|---|---|
| React customer | `/` | Customer sign-in, accounts, transfers and recent activity |
| Angular admin | `/` | Operator overview, risk queue, analytics, recovery and audit |
| Angular admin | `/payment-operations` | Payment investigation and controlled replay |
| Angular admin | `/transaction-network` | Transaction network view |
| Angular admin | `/fraud-intelligence` | Fraud intelligence operations |
| Angular admin | `/compliance` | Compliance workspace with role guard |

The React and Angular apps are separate Vite/Angular applications and are intended to be served behind the Banking BFF/reverse-proxy configuration documented in the platform deployment guides.

## Validation boundaries

Static source structure checks were performed for the Phase 72 additions. Frontend dependency installation and production builds were not run in this environment because the frontend `node_modules` directories are absent. Live Keycloak, BFF, backend API, browser accessibility and cross-browser end-to-end tests were not run. The CSV export and dashboard refresh require the existing authenticated API endpoints to be reachable.

## Operational notes

- Do not place balances, account IDs, tokens or customer identifiers in analytics/telemetry labels.
- Keep access tokens in the existing OIDC client flow; do not persist bearer tokens in local storage manually.
- A transfer response is a request/status acknowledgement, not proof of final settlement. Customers should rely on the returned lifecycle status and subsequent account activity.
- The application is a demonstration portfolio and is not connected to real payment rails.
