# Kafka Event Bridge

Consumes banking events and forwards validated events to the internal BFF. The bridge now uses manual offset commits: offsets are committed only after successful forwarding or successful DLQ publication. If forwarding and DLQ publication both fail, the offset is not committed and Kafka can redeliver the record.

Payment command primitives are in `src/payment-worker.js`. They validate command envelopes and enforce an injected idempotency-store contract. `InMemoryIdempotencyStore` is for local tests only; production requires durable unique-key claims, atomic state transitions, and retention policy in PostgreSQL or another strongly consistent store.

Retry topic naming is provided as a primitive; this phase does not yet implement a production retry scheduler, Kafka transactions, or a complete command consumer deployment. Consumers must be idempotent because delivery is at-least-once.

Run `npm test` from this directory.
