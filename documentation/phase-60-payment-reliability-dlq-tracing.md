# Phase 60 — Payment reliability, dead-letter recovery and trace propagation

## Delivered
- Dead-letter envelope builder records original Kafka topic/partition/offset/key, failure metadata, payload and SHA-256 checksum.
- Validation detects payload tampering before operational inspection or replay.
- Controlled replay request requires a named operator, `PAYMENT_OPERATIONS_ADMIN` role and a reason of at least 10 characters.
- Replay creates a new command UUID and preserves the original command UUID in `replayOf`; the original DLQ record remains unchanged.
- Only the three supported payment command types can be replayed.
- Correlation and causation headers are propagated; W3C traceparent is copied only when it matches the expected version-00 shape.

## Operational safety
Replay is a new command, not a rewind of a Kafka offset. The payment command handler must still enforce durable idempotency and payment-state validation. The new command identity must be paired with the original business idempotency key so a replay cannot execute a payment twice. The helper creates an approved replay request; it does not itself publish to Kafka or authorize a real operator. A production API must derive roles from verified JWT claims and persist the replay request and audit record transactionally.

## Integration boundaries
This phase supplies tested DLQ envelope and replay primitives. It does not yet add a running DLQ consumer, administrative REST endpoints, a durable replay-request table, an OpenTelemetry SDK/exporter, or live Kafka/PostgreSQL integration. Trace context propagation is header support only, not end-to-end distributed tracing instrumentation.

## Tests
`tests/dlq/dead-letter.test.js` covers source metadata/checksum, tamper rejection, role and reason requirements, replay identity, unsupported payload rejection and trace-header validation.
