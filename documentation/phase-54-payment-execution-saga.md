# Phase 54 — Payment execution and distributed saga foundations

## Added capabilities
- Immutable payment execution snapshots with explicit legal state transitions and optimistic version counters.
- Idempotency-key/request-fingerprint binding to prevent a repeated key from being reused for a different payment request.
- Saga step records with forward and compensation command payloads.
- Reverse-order compensation planning for completed steps.
- PostgreSQL migration V6 for execution, saga-step and execution-event persistence.

## Execution lifecycle
`CREATED -> RESERVED -> DISPATCHED -> SETTLED` is the normal path. Failures may transition to `FAILED`; dispatched payments may also require compensation. Terminal transitions are deliberately constrained. A real application should persist state changes and the corresponding event in one database transaction, using the version field for optimistic concurrency.

## Idempotency
The database enforces a unique idempotency key. The associated request fingerprint must be compared on retries: same key plus same fingerprint returns the existing execution; same key plus a different fingerprint is a conflict. Fingerprint construction must use a canonical representation of the material payment fields and a cryptographic hash.

## Saga behavior
The domain computes compensation order in reverse completion sequence. It does not execute external compensation commands. Application adapters must make each forward and compensating operation idempotent, persist each result, and route exhausted failures to an operational queue for manual resolution. Some external payment actions are not truly reversible; compensation may mean a separate refund or recall workflow rather than erasing a settlement.

## Database and validation
Migration `V6__payment_execution_and_saga.sql` depends on the Phase 52 `payment_instruction` table. JUnit tests cover state transitions, required failure codes, idempotency conflicts, reverse-order compensation and invalid compensation attempts.

## Boundaries
No live Kafka worker, distributed lock, database transaction manager, payment network adapter or external compensation handler is implemented in this phase. The saga and outbox tables are persistence foundations, not proof of exactly-once processing. The intended delivery semantics remain at-least-once with idempotent consumers.
