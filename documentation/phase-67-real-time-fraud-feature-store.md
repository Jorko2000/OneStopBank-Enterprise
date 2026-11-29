# Phase 67 — Real-Time Fraud Feature Store

## Delivered
- Added an event-ingestion feature store adapter backed by SQLite WAL for local demonstration.
- Event IDs are unique and ingestion is idempotent.
- Customer snapshots calculate 1-hour and 5-minute transaction velocity, 24-hour cumulative amount, known devices and beneficiaries, last observed country and feature freshness.
- Added `POST /v1/fraud/features/events` and `GET /v1/fraud/features/customers/{customer_id}`.
- Added tests for duplicate delivery, rolling aggregates, staleness and timezone validation.

## Operational boundaries
This is a local reference adapter, not a distributed Redis feature store. It does not yet consume Kafka directly, enforce customer-level authorization, apply retention/TTL policies, or provide strongly consistent cross-region feature updates. Snapshot reads are suitable for demonstration and offline tests; production deployment should use Redis Cluster or another shared low-latency store, event-time windowing, partitioning, retention, schema evolution and replay/backfill controls.

## Integration note
The endpoints provide an online feature snapshot contract. The existing model-serving request still accepts explicit feature values; a subsequent integration phase should fetch the snapshot server-side and derive model features from trusted stored history rather than client-supplied velocity counters.
