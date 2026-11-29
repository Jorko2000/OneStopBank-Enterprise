# Ledger Service – first implementation milestone

Spring Boot service demonstrating:
- integer minor-unit money representation;
- pessimistic account row locking;
- deterministic lock ordering for two-account transfers;
- atomic debit/credit balance changes and journal writes;
- unique idempotency key;
- immutable journal-entry API model;
- Flyway PostgreSQL schema migration;
- H2-backed application tests.

## Run

From this directory:

```bash
mvn test
mvn spring-boot:run
```

The service expects the local PostgreSQL from the root `docker compose up -d`.
Default port: `8083`.

## Demo API

Create two accounts:

```bash
curl -X POST http://localhost:8083/api/v1/accounts \
  -H "Content-Type: application/json" \
  -d '{"customerId":"customer-001","currency":"EUR"}'
```

The response contains `accountId`. Create another account and then fund the source
account using a controlled test fixture or a future administrative funding workflow.
Do not expose arbitrary balance mutation endpoints in a real banking system.

Transfer:

```bash
curl -X POST http://localhost:8083/api/v1/transfers \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: transfer-demo-001" \
  -d '{"sourceAccountId":"SOURCE_UUID","destinationAccountId":"DESTINATION_UUID","amountMinor":1250,"currency":"EUR","reference":"demo"}'
```

`amountMinor: 1250` means EUR 12.50. The starter intentionally has no public deposit
endpoint: money creation must be represented by a controlled, auditable funding event
or a balanced posting against an approved system/clearing account.

## Important next hardening steps

- Add tenant/customer authorization; this starter has no authentication yet.
- Add idempotency request fingerprinting and handle concurrent duplicate-key races
  with a database uniqueness conflict recovery path.
- Add ledger invariant validation at the database/application boundary.
- Add reversal and adjustment workflows as compensating journal entries.
- Add outbox table and publisher in the same transaction.
- Add Testcontainers PostgreSQL tests and concurrent stress tests.
- Separate account metadata ownership from ledger balances in the final service boundary.
- Add currency exponent metadata instead of assuming every currency has two decimals.
