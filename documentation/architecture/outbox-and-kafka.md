# Transactional Outbox and Kafka

The ledger writes the journal transaction, debit/credit journal lines and outbox event
in the same PostgreSQL transaction. A separate scheduled publisher reads pending
outbox rows and publishes them to `banking.transaction.events`.

## Delivery semantics

This design provides durable at-least-once publication, not exactly-once business
effects. A process can publish successfully and crash before marking the row published.
The event may then be sent again. Consumers must deduplicate by `eventId` or enforce
unique business constraints.

## Partitioning

The Kafka record key is the aggregate identifier. Events for the same aggregate are
routed to the same partition, preserving order within that partition.

## Production hardening still required

- Use `FOR UPDATE SKIP LOCKED` or a claim/lease column when multiple publisher replicas run.
- Add exponential retry and a dead-letter/poison-event policy.
- Add event schema compatibility checks and Schema Registry.
- Add correlation/trace propagation.
- Monitor outbox age, pending count and publish failures.
- Consider CDC with Debezium for high-throughput publication.
- Ensure consumer inbox/deduplication writes are atomic with consumer side effects.
