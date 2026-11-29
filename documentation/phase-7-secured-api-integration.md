# Phase 7 — Secured API foundations

## Delivered in this phase
- Spring Security OAuth2 Resource Server dependencies for ledger and transaction services.
- JWT signature/issuer validation configured against the local Keycloak realm.
- Keycloak `realm_access.roles` mapped to Spring Security `ROLE_*` authorities.
- Actuator health/info endpoints public; banking API endpoints require authentication.
- Ledger endpoint `GET /api/v1/accounts/me` returns accounts belonging to JWT `sub`.
- Ledger account detail endpoint checks account ownership against JWT `sub`.
- Account creation is restricted to `BANK_OPERATOR` or `ADMINISTRATOR`.
- Explicit local CORS allowlist for Angular and React development origins.
- React customer portal retrieves its account list from the authenticated ledger API.

## Start and test locally
1. Start Postgres, Kafka and Keycloak as described in Phase 6.
2. Ensure Keycloak realm import has occurred and create a user in `onestopbank`.
3. For a customer user, assign the `CUSTOMER` realm role.
4. Run the ledger service on port 8083 and transaction service on port 8084.
5. Run React on port 5173 and sign in.
6. The React portal calls `GET http://localhost:8083/api/v1/accounts/me` with a bearer token.
7. Create test accounts through an operator token:
   `POST /api/v1/accounts` with JSON `{ "customerId": "<customer user's exact sub>", "currency": "EUR" }`.
   Account provisioning is operator-only; do not expose account creation to public users.

## Important limitations
- This phase is an authentication and account-read integration foundation, not a complete banking API.
- The transaction service currently requires authentication but does not yet persist the authenticated customer subject on each transfer or independently prove source-account ownership. Do not expose transfer initiation as a production customer feature until that ownership check is implemented end-to-end.
- Ledger internal transfer posting remains an internal service boundary that needs workload identity/mTLS and a separate service audience. Current local setup does not establish that production trust boundary.
- The services validate JWT issuer/signature through Keycloak discovery, but audience validation, token exchange/service credentials, rate limits, security audit events, and production HTTPS still need implementation.
- Account creation is for bank operators/admins only. There is no self-service account opening, KYC, sanctions screening, or customer onboarding.
- Transaction history and transfer APIs are not yet connected to the React or Angular screens.
- No live balances are seeded; the React portal displays an empty state until an operator creates an account for the signed-in user's exact Keycloak subject.
- CORS is limited to the two local development origins and must be externalized/hardened for deployment.
