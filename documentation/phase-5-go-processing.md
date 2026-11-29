# Phase 5 — Go distributed processing

## Delivered
1. Kafka notification consumer for the ledger outbox event topic.
2. Versioned event envelope validation and explicit synchronous offset commits.
3. Bounded worker pool with cancellation, back-pressure, and unit tests.
4. Reconciliation comparison engine with duplicate-reference validation and deterministic differences.
5. HTTP endpoint for reconciliation comparisons.

## Reliability semantics
The notification consumer uses at-least-once processing. It commits only after the handler succeeds. A crash after an external provider accepts a notification but before Kafka offset commit can cause a retry. Therefore production delivery must use a durable inbox/outbox and provider idempotency keyed by `eventId`. Do not describe this as exactly-once delivery.

The consumer currently processes one message at a time per process to avoid unsafe out-of-order commits across Kafka partitions. Scale horizontally with a consumer group after adding durable idempotency and partition-aware processing.

## Reconciliation semantics
Records are matched on stable reference, exact integer minor-unit amount, and currency. Missing records and amount/currency mismatches are returned separately. Duplicate references and invalid records are rejected rather than silently overwritten.

## Next production hardening
- Add a dead-letter topic and poison-message policy with audited replay.
- Persist notification inbox/delivery state in PostgreSQL.
- Add provider adapters with timeouts, retry budgets, circuit breakers, and idempotency keys.
- Import signed settlement files/API statements and persist reconciliation runs.
- Add reconciliation scheduling, exception ownership, and approval workflow.
- Add OpenTelemetry traces/metrics and Kafka lag dashboards.
- Add Testcontainers integration tests and chaos/failure tests.
- Secure service-to-service traffic and administrative reconciliation endpoints.
