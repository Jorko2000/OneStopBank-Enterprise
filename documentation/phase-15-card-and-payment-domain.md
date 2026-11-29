# Phase 15 — Card management and payment lifecycle

## Delivered
- New Spring Boot `payment-service` on port 8086.
- Card issuance, customer-owned card listing, freeze/unfreeze and spending-limit updates.
- Merchant authorization with an idempotency key.
- Payment capture, authorization reversal, partial refund and full refund lifecycle.
- Integer minor-unit amounts, currency validation, optimistic version columns,
  database uniqueness/check constraints and customer ownership checks.
- Keycloak JWT resource-server protection and configurable CORS.
- Flyway schema, Dockerfile and domain unit tests.

## API overview
- `POST /api/v1/cards`
- `GET /api/v1/cards`
- `POST /api/v1/cards/{id}/freeze`
- `POST /api/v1/cards/{id}/unfreeze`
- `PUT /api/v1/cards/{id}/limits`
- `POST /api/v1/cards/{id}/authorizations` (requires `Idempotency-Key`)
- `GET /api/v1/payments/{id}`
- `POST /api/v1/payments/{id}/capture`
- `POST /api/v1/payments/{id}/reverse`
- `POST /api/v1/payments/{id}/refunds`

## Local configuration
Configure `PAYMENT_DATABASE_URL`, `POSTGRES_USER`, `POSTGRES_PASSWORD`,
`KEYCLOAK_ISSUER_URI`, and `CORS_ALLOWED_ORIGINS`, then run:

```bash
cd applications/backend/java/payment-service
mvn spring-boot:run
```

## Critical scope and production gaps
This is a payment lifecycle domain starter, not a card network/acquirer integration.
It does not store PAN/CVV, issue physical cards, perform EMV/3-D Secure, connect to
Visa/Mastercard, settle funds, or post captures/refunds to the authoritative ledger.
Card issuance currently accepts an account UUID but does not verify account ownership
against ledger-service; add authenticated service-to-service account verification
before enabling the endpoint in a shared environment.
The `spent_today_minor` field is charged at authorization and is not released on
reversal or adjusted on partial capture/refund; production accounting needs a separate
authorization-hold and clearing ledger. Daily-limit concurrency needs a pessimistic
or atomic database update strategy. Optimistic versioning alone may surface conflicts
rather than transparently retry them.
Never use real cardholder data in this educational project.
