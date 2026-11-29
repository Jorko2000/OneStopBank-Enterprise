# Phase 58 — Payment Operations Backend

## Delivered
Implemented the Phase 57 payment-operations API in the Java transaction service at `/api/v1/operations/payment-operations`.

- `GET /` supports status/search filters and bounded Spring Data pagination (0–200 rows).
- `GET /summary` returns total, in-progress, failed and overdue counts.
- `GET /{paymentId}` returns payment details and the latest 100 operational audit events.
- `POST /{paymentId}/replay` validates the expected optimistic-lock version, requires a nonblank reason, permits only FAILED and RECONCILIATION_REQUIRED states, records an audit entry and writes a replay command to the outbox in the same database transaction.

All endpoints require authentication and `ADMINISTRATOR`, `OPERATIONS_ANALYST` or `COMPLIANCE_OFFICER` role. Replay returns HTTP 202 and queues a command; it does not mark the payment settled or execute an external rail operation.

## Persistence
Migration `V7__payment_operations_backend.sql` creates the operational payment projection, audit history and outbox. JPA optimistic locking uses the `version` column. The outbox row is inserted transactionally with the status change and audit event.

## Integration boundary
The operational payment table is a projection table. A production payment lifecycle event consumer must populate/update it from canonical payment/transaction events. This phase does not implement that projection consumer or an outbox publisher, and it does not claim that the dashboard is populated automatically. The replay outbox is durable but requires a worker to publish commands. Authenticated role mapping depends on the deployment's JWT authority converter. PostgreSQL migration and full Maven tests were not executed here.
