# Phase 55 — Distributed payment worker foundations

## Delivered
- Kafka event bridge offset management changed from automatic commits to manual batch commits after processing.
- Valid events are acknowledged only after BFF forwarding succeeds; invalid or exhausted events are acknowledged only after DLQ publication succeeds. If DLQ publication fails, the batch callback throws and the offset is not committed, allowing redelivery.
- Payment command envelope validation for execute, cancel and reconcile commands.
- Injected idempotency-store contract with fingerprint conflict detection, completed-result replay and in-progress duplicate handling.
- Local in-memory store adapter for tests only.
- Bounded retry-topic naming helper.

## Delivery semantics
This is at-least-once processing, not exactly-once execution. A crash after an external side effect but before durable completion can cause redelivery. The business executor must use a downstream idempotency key, and the production idempotency store must use durable unique constraints and atomic transactions. A production outbox publisher should atomically persist business state and event intent, then publish with stable event IDs.

## Operational notes
The bridge commits the last processed offset plus one for each batch. Do not increase concurrency or enable parallel batch processing without preserving per-partition ordering and offset safety. DLQ topics must be provisioned with suitable retention, access controls and alerting. Retry topic naming exists, but delayed retry scheduling and retry consumers are not implemented here.

## Validation boundaries
Node unit tests cover envelope validation, duplicate delivery, fingerprint conflicts, failure recovery and retry topic naming. Live Kafka, BFF, PostgreSQL idempotency persistence, crash injection and end-to-end payment execution are not claimed as tested. The in-memory idempotency store is explicitly non-durable and unsuitable for multi-instance production.
