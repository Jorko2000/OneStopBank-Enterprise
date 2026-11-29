# Phase 12 — Security configuration and event resilience

## Delivered

### Notification consumer dead-letter routing
The Go notification consumer now accepts a configurable `KAFKA_DLQ_TOPIC` (default `banking.transaction.events.dlq`).

- Invalid JSON payloads are published to the DLQ with the original Kafka key, value, headers, timestamp and an `x-onestopbank-dlq-reason` header.
- Structurally invalid events are also sent to the DLQ.
- The source Kafka offset is committed only after the DLQ write succeeds.
- If the DLQ write fails, the source message remains uncommitted and will be retried.
- Valid events are still committed only after the notification handler returns successfully.
- Handler failures are not immediately sent to the DLQ because they may be transient; they remain eligible for retry.

### CORS configuration externalization
The Java ledger and transaction services now read browser origins from `CORS_ALLOWED_ORIGINS` (comma-separated). Local defaults remain localhost:4200 and localhost:5173. Production deployments should provide the exact trusted frontend origins and avoid wildcard origins.

### Operational configuration
- Notification DLQ topic is configurable through `KAFKA_DLQ_TOPIC`.
- The source event topic and consumer group remain configurable through existing environment variables.

## Local configuration example
```bash
KAFKA_BROKERS=localhost:9092
KAFKA_TOPIC=banking.transaction.events
KAFKA_DLQ_TOPIC=banking.transaction.events.dlq
KAFKA_GROUP_ID=onestopbank-notifications
CORS_ALLOWED_ORIGINS=https://operations.example.com,https://banking.example.com
```

## Important limitations and next steps
- The notification handler currently logs an event; it does not send email, SMS or push messages.
- There is no durable consumer inbox/idempotency table yet. Kafka is at-least-once, so a process crash after a side effect but before offset commit can repeat the handler. A provider adapter must use `eventId` as its idempotency key, and a production consumer should persist processed event IDs before acknowledging.
- No automatic DLQ replay tool or operator UI is included. DLQ records require a controlled inspection and replay procedure.
- The current DLQ design routes malformed/invalid records, but repeated transient handler failures are retried without a bounded retry counter. Add a retry topic or attempt metadata and a poison-message policy before production.
- The Kafka DLQ topic must exist or broker topic auto-creation must be enabled. Production should provision it explicitly with retention, replication factor and ACLs.
- CORS is not an authentication control. JWT validation and server-side authorization remain mandatory.
- Go formatting completed. `go test ./...` could not complete in this environment because the Go build cache was not writable and the Kafka dependency's `go.sum` entry was unavailable locally. Run `go mod tidy` and `go test -race ./...` in CI.
