# Phase 47 — Open Banking and External Financial Integrations

## Scope

This phase adds a sandbox-oriented Open Banking boundary to the Node.js Banking BFF: account-information consent lifecycle scaffolding, payment-initiation requests, idempotency, provider webhook signature verification, and a PostgreSQL reference schema.

## API surface

| Method | Route | Purpose |
|---|---|---|
| POST | `/api/v1/open-banking/consents` | Create a customer-scoped consent request |
| GET | `/api/v1/open-banking/consents` | List the authenticated customer's consents |
| POST | `/api/v1/open-banking/consents/{id}/revoke` | Revoke a customer-owned consent |
| POST | `/api/v1/open-banking/payments` | Record an idempotent payment-initiation request |
| GET | `/api/v1/open-banking/payments/{id}` | Read a customer-owned payment request |
| POST | `/internal/v1/open-banking/provider-webhook` | Verify HMAC signature on provider callback |

## Security controls

- Customer routes require the existing Keycloak JWT authentication middleware.
- Consent and payment reads are scoped to the authenticated subject.
- Payment initiation requires an `Idempotency-Key` and validates IBAN shape, ISO-style currency code, positive integer minor units, and bounded amount.
- Webhook callbacks require an HMAC-SHA256 signature in `X-Provider-Signature`; comparison is constant-time.
- Provider secrets must be injected through Vault or a cloud secret manager.

## Explicit integration boundary

The current provider authorization redirect and payment execution are intentionally sandbox placeholders. No external bank, licensed account-information/payment-initiation provider, PSD2 certificate, eIDAS/QWAC/QSealC material, or payment rail is connected. The current in-memory store is for local demonstration only. The SQL schema defines the durable persistence target; it is not wired into the route handlers yet.

Before production: implement provider-specific adapters; persist consent/payment/inbox records transactionally; encrypt provider tokens; implement consent authorization callback/state/PKCE; enforce SCA and applicable regulatory requirements; add webhook event replay protection and provider allowlists; obtain legal/compliance approval; and run end-to-end tests against an authorized sandbox.

## Data flow

1. Customer authenticates with Keycloak.
2. Customer creates an AIS consent request with bounded scopes and expiry.
3. A provider adapter (not yet connected) would redirect the customer to the bank for authorization/SCA.
4. Customer submits a PIS request with a unique idempotency key.
5. The current implementation records a `PENDING_AUTHORIZATION` request only; it does not debit an account or send money.
6. Provider webhook signatures are verified before any future callback processing.

## Test coverage added

- Subject-scoped idempotency behavior in the domain store.
- Consent usability requires authorized status and non-expired expiry.
- HMAC webhook signature validation and tamper rejection.
