# Phase 68 — Redis & Kafka Feature Integration

## Delivered
- Added `RedisFeatureStore`, an optional Redis-backed online feature store. Event deduplication, sorted-set timeline insertion and event payload persistence are performed in one Lua script, avoiding a split-write window within Redis.
- Added a Kafka feature worker using `confluent-kafka`. It disables auto-commit and commits each message only after event validation and Redis ingestion succeed. Redis deduplication makes redelivery safe after a crash between Redis write and Kafka offset commit.
- Added configurable API backend selection using `FRAUD_FEATURE_BACKEND=redis`; SQLite remains available with `FRAUD_FEATURE_BACKEND=sqlite`.
- Updated Docker Compose to run the fraud API against Redis by default and added a dedicated Kafka-to-Redis feature worker.
- Feature snapshots include rolling 5-minute/1-hour counts, 24-hour amount, known devices/beneficiaries, last country and staleness.

## Configuration
- `FRAUD_FEATURE_BACKEND`: `redis` or `sqlite` (default in Compose: `redis`).
- `REDIS_URL`: Redis connection URL; Compose injects the configured local Redis password.
- `FRAUD_FEATURE_TOPIC`: Kafka source topic (default `banking.transaction.events`).
- `FRAUD_FEATURE_GROUP_ID`: consumer group (default `onestopbank-fraud-features`).
- `KAFKA_BROKERS`: broker list (default `kafka:29092`).

## Delivery semantics
The worker commits Kafka offsets synchronously only after successful Redis ingestion. Redis Lua script uses a unique event key with a 48-hour TTL and writes the customer timeline and payload atomically. This is at-least-once processing with deduplication, not a claim of Kafka exactly-once semantics. Events older than the 48-hour retention window are no longer guaranteed to be deduplicated. Use a durable event retention policy aligned with the upstream replay horizon for production.

## Operational boundaries
The Redis snapshot currently reads the customer's retained event timeline and computes aggregates at request time; it is a reference implementation, not an optimized materialized aggregate store. Customer IDs are used in Redis key names and should be tokenized or mapped to opaque internal IDs in production. The worker currently expects the transaction event JSON fields documented by `normalize_event`; incompatible event envelopes must be mapped before enabling the consumer. Compose changes are configuration only until the containers are actually started and verified.

## Validation
Tests cover Lua-backed deduplication behavior through a fake Redis client, snapshot aggregation, timezone validation and Kafka event normalization. Live Redis/Kafka integration, load testing and Docker Compose startup are not claimed unless separately executed.
