# Phase 20 — Risk event streaming and operational telemetry

## Architecture delivered

1. `RiskDecisionRecorder` writes the risk decision audit row and an outbox event in
   the same PostgreSQL transaction.
2. `RiskOutboxPublisher` polls pending outbox rows and publishes JSON events to
   Kafka topic `banking.fraud.risk-decisions`.
3. Successful publishes mark the outbox row `PUBLISHED`; failures increment attempts
   and apply bounded exponential retry delay.
4. The Go `fraud-stream-consumer` reads the topic as a consumer group, validates event
   identity, decision, score, and model version, then commits successful messages.
5. Invalid records are copied to `banking.fraud.risk-decisions.dlq`; the source offset
   is committed only after the DLQ write succeeds.
6. Micrometer counters expose outbox publish successes and failures through the
   transaction service Prometheus endpoint.

## Event contract

`eventId`, `transactionId`, `decision`, `riskScore`, `reasons`, `modelVersion`,
`policyVersion`, and `occurredAt`.

The Kafka message key is the transaction UUID to preserve per-transaction ordering
within a partition.

## Local setup

- Start infrastructure with `docker compose up -d postgres kafka`.
- Run the transaction service with `KAFKA_BOOTSTRAP_SERVERS=localhost:9092`.
- Start the Go consumer with `KAFKA_BROKERS=localhost:9092`.
- The Docker Compose consumer service can be started with
  `docker compose up -d fraud-stream-consumer` once Kafka is healthy.
- Inspect topics and messages through Kafka UI at `http://localhost:8080`.

## Reliability and production limitations

The outbox makes the database decision record and event intent atomic. Publishing is
at-least-once: a crash after Kafka accepts a message but before the database row is
marked PUBLISHED can produce a duplicate. Consumers must deduplicate by `eventId`
using a durable inbox before causing non-idempotent side effects.

The current publisher is suitable for a single local instance. Multi-replica production
deployment needs row claiming with `FOR UPDATE SKIP LOCKED` or leases to prevent
concurrent publishers from selecting the same pending rows. The Go consumer currently
logs valid events rather than writing an analytics store, and the DLQ requires retention,
ACLs, alerting, and a replay procedure. Kafka topic partition count, replication,
retention, TLS/SASL, schema registry/compatibility, and event PII review must be
defined for production. Full end-to-end delivery and Java/Go tests must be run in CI.
