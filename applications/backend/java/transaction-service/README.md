# Transaction Service

A first orchestration service for the OneStopBank transfer workflow.

## Flow

1. Validate transfer request and idempotency key.
2. Persist a transfer intent.
3. Call Go Risk Engine.
4. Route manual-review and rejection decisions.
5. For approved risk decisions, call Java Ledger Service with the same idempotency key.
6. Persist the ledger transaction reference and final state.

## Run

Start local PostgreSQL, then start the Go risk-engine and Java ledger-service.
From this directory:

```bash
mvn test
mvn spring-boot:run
```

Port: `8084`.

## API

```http
POST /api/v1/transactions/transfers
Idempotency-Key: unique-client-request-id
Content-Type: application/json
```

```json
{
  "sourceAccountId": "SOURCE_UUID",
  "destinationAccountId": "DESTINATION_UUID",
  "amountMinor": 1250,
  "currency": "EUR",
  "reference": "invoice-123"
}
```

Query:

```http
GET /api/v1/transactions/{transactionId}
```

## Important limitations

This is an orchestration starter, not a completed production Saga. It uses synchronous
service calls and a persisted state machine. Before production-like use, implement:
- durable recovery worker for stuck states;
- request fingerprint persisted for idempotency;
- retry/backoff and timeout policies;
- explicit `UNKNOWN`/reconciliation state for ambiguous ledger timeouts;
- customer identity propagation instead of demo-customer;
- authorization and service-to-service authentication;
- Testcontainers tests against PostgreSQL and fault-injection tests;
- transactional outbox for transaction-service lifecycle events.
