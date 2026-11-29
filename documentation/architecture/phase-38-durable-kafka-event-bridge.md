# Phase 38 — Durable Kafka Event Bridge

## Objective

Replace the Phase 37 process-local-only event ingress path with a separately deployable Node.js Kafka consumer that forwards canonical domain events to the BFF internal ingestion endpoint. This phase establishes durable broker-backed consumption and a bounded dead-letter path; it does not claim exactly-once browser delivery.

## Topology

```mermaid
flowchart LR
  A[Java / Go domain services] --> B[Transactional outbox]
  B --> C[(Kafka domain topics)]
  C --> D[Node.js Kafka Event Bridge]
  D -->|validated event| E[Node.js Banking BFF]
  E --> F[Authenticated SSE clients]
  D -->|invalid / retries exhausted| G[(Topic-specific DLQ)]
```

## Topics

- `banking.account.events`
- `banking.transaction.events`
- `banking.payment.events`
- `banking.risk.events`
- Corresponding dead-letter topics ending in `.DLQ`.

Run `scripts/kafka/create-topics.sh` after starting the local Kafka broker. The bridge disables Kafka auto-topic creation and requires these topics to exist.

## Processing behavior

1. KafkaJS consumes records using the configured consumer group.
2. The bridge validates event ID, event type, subject, aggregate ID, timestamp and data object.
3. Invalid records are sent to the matching DLQ with original topic and error headers.
4. Valid events are posted to `POST /internal/v1/events` using `X-Event-Ingest-Token`.
5. Transient delivery failures receive up to five attempts by default with bounded exponential backoff.
6. Exhausted records are sent to the source topic's DLQ.
7. KafkaJS commits after the handler completes; failure to publish to DLQ throws and leaves the record eligible for redelivery.

## Delivery guarantees and caveats

- Delivery is at-least-once. A process crash after BFF acceptance but before Kafka offset commit can cause duplicate delivery.
- Stable `eventId` is preserved. The BFF currently does not provide a durable idempotency store for event ingestion; add a database/Redis-backed inbox with a uniqueness constraint before production.
- BFF SSE fan-out remains process-local in this phase. Multiple BFF replicas need Redis Pub/Sub or a shared event stream adapter before horizontal scaling.
- Kafka source and DLQ retention, partition counts, replication, alerting and replay policy must be configured for each environment.
- Local Compose Kafka is PLAINTEXT. Production requires TLS/SASL, ACLs, private networking and secret management.
- A single consumer group distributes partitions across bridge replicas; ensure BFF URL and shared ingestion secret are configured consistently.

## Local run

```bash
docker compose up -d kafka
./scripts/kafka/create-topics.sh
# Start the BFF separately on port 8091 with EVENT_INGEST_TOKEN set.
docker compose --profile integration up -d --build kafka-event-bridge
```

Set the same `EVENT_INGEST_TOKEN` in the BFF and bridge. If the BFF is running in a container on the same Compose network, change `BFF_INTERNAL_EVENTS_URL` to its service DNS name rather than `host.docker.internal`.

## Verification

The bridge has isolated Node.js unit tests for event validation and retry backoff. Kafka broker integration, DLQ behavior against a live broker, BFF connectivity, and end-to-end browser delivery must be exercised in a running Docker environment; they are not implied by the unit tests.
