# Go backend services

## Risk engine
The Go risk engine evaluates synchronous transfer risk signals for the Java transaction orchestrator.

## Notification engine (Phase 5)
- Consumes `banking.transaction.events` using a Kafka consumer group.
- Validates the versioned event envelope.
- Uses a bounded worker pool to apply back-pressure.
- Commits a Kafka offset only after the handler succeeds.
- Handles one record at a time per process in this initial safe baseline.

Run:
```bash
cd applications/backend/go/notification-engine
go mod tidy
KAFKA_BROKERS=localhost:9092 go run ./cmd/notification-engine
go test ./...
```

The current handler logs a notification intent; it does not send real email, SMS, or push messages.
Malformed messages intentionally remain uncommitted. A production deployment must add a dead-letter topic, alerting, replay tooling, and a poison-message policy. The handler must use `eventId` as an idempotency key with a durable inbox/provider-side idempotency. Kafka delivery is at-least-once, not exactly-once.

## Reconciliation engine (Phase 5)
Compares internal ledger records against external settlement/provider records by stable reference, amount in minor units, and currency.

Run:
```bash
cd applications/backend/go/reconciliation-engine
go test ./...
go run ./cmd/reconciliation-engine
```

`POST http://localhost:8085/api/v1/reconciliation/compare` accepts:
```json
{
  "ledger": [{"reference":"TX-100","amountMinor":1250,"currency":"EUR"}],
  "external": [{"reference":"TX-100","amountMinor":1250,"currency":"EUR"}]
}
```

This is a deterministic comparison core, not yet a scheduled bank-statement importer or a production settlement integration.
