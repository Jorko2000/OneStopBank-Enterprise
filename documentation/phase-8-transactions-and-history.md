# Phase 8 — Transaction history and secure money movement

## Delivered
- Ledger transaction history endpoint:
  `GET /api/v1/accounts/{accountId}/transactions?page=0&size=20`
- History is sourced from journal entries and includes transaction reference, debit/credit direction, amount in minor units, currency, status, timestamp, and counterparty account identifier.
- Pagination is bounded to 1–100 records per request.
- History endpoint verifies account ownership against the authenticated Keycloak subject.
- Ledger transfer posting now independently verifies source-account ownership, even if called directly rather than through the orchestrator.
- Transaction orchestration looks up the source account through the ledger using the caller's bearer token and verifies ownership, active status, and currency before risk evaluation.
- The end-user bearer token is propagated to ledger posting, so the ledger performs its own ownership check.
- Transfer records persist the authenticated customer subject. Flyway migration V2 adds the ownership column and index.
- Transfer status lookup checks that the authenticated subject owns the transfer.
- React customer portal loads paginated recent transaction history and includes a transfer request form with amount conversion to integer minor units and an idempotency key.

## API examples

### Read account history
```http
GET /api/v1/accounts/{accountId}/transactions?page=0&size=20
Authorization: Bearer <access-token>
```

### Initiate a transfer
```http
POST /api/v1/transactions/transfers
Authorization: Bearer <access-token>
Idempotency-Key: <unique-request-key>
Content-Type: application/json

{
  "sourceAccountId": "SOURCE-ACCOUNT-UUID",
  "destinationAccountId": "DESTINATION-ACCOUNT-UUID",
  "amountMinor": 1250,
  "currency": "EUR",
  "reference": "Invoice 2026-11"
}
```

The source account must belong to the authenticated Keycloak subject. The ledger independently repeats the ownership check before posting. The destination account must exist, be active, and use the same currency; the ledger enforces these conditions during posting.

## Local demonstration sequence
1. Start PostgreSQL, Kafka, and Keycloak.
2. Run ledger service on 8083 and transaction service on 8084.
3. Create two test accounts as a bank operator, using the intended customer's exact Keycloak subject as `customerId`.
4. Sign in to the React customer portal as that customer.
5. Select the source account, enter the destination account UUID, amount and reference, then submit.
6. The transaction orchestrator calls the Go risk engine and, if approved, calls the ledger. The ledger records balanced debit/credit entries and publishes its outbox event.
7. Refresh account history to inspect the posted journal entry.

## Important limitations
- The React transfer form is a portfolio demonstration. It does not implement beneficiary management, step-up authentication, transfer confirmation review, sanctions screening, payment rails, or regulatory checks.
- The browser creates a fresh idempotency key per submit. A production UI should persist the same key for retries of the same logical submission and prevent accidental duplicate clicks.
- The transaction orchestrator still uses synchronous service calls and does not yet have a durable recovery worker for transfers stuck in APPROVED after an ambiguous downstream failure.
- The current history query performs additional journal lookups per row; optimize with a projection/join query for high-volume accounts.
- The API does not yet support date, direction, status, or amount filters.
- No production build or integration tests were run here because Maven is unavailable in the environment. Validate with Maven and the local Docker stack before presenting the workflow as executable end-to-end.
