# Phase 24 — Advanced fraud intelligence and behavioral pattern detection

## Delivered

The Python Fraud Intelligence service now maintains a persistent transaction history
and derives behavioral signals from events observed by the service itself.

### Behavioral signals

- Customer transaction velocity over one hour.
- Rapid transaction sequences over five minutes.
- Cumulative transaction amount over 24 hours.
- Repeated similar transaction amounts over 24 hours (a structuring-like pattern signal).
- First-seen device for a customer.
- Country change relative to the customer's latest observed country.

The rules return an explainable risk score, decision, reason codes and observed signal
counts. The response is decision support only; it is not a trained machine-learning
prediction or a legal finding of structuring or money laundering.

### Persistent event history and idempotency

- SQLite-backed event history, configured by `FRAUD_DB_PATH`.
- Docker Compose mounts a persistent named volume `fraud_data`.
- Transaction ID is the event idempotency key.
- Duplicate delivery returns `DUPLICATE_EVENT` and does not count the event twice.
- Reusing a transaction ID with different customer, amount or currency returns HTTP 409.
- A process-local lock and SQLite `BEGIN IMMEDIATE` protect the local demo write path.

### API

`POST /v1/fraud/score`

Example request:
```json
{
  "transaction_id": "tx-1001",
  "customer_id": "customer-42",
  "amount_minor": 250000,
  "currency": "EUR",
  "device_id": "device-a",
  "country_code": "BG"
}
```

`GET /v1/fraud/customers/{customer_id}/activity` returns 24-hour transaction count
and cumulative amount.

### Configuration

- `FRAUD_DB_PATH` — SQLite database file.
- `FRAUD_HIGH_VALUE_MINOR` — single-transaction high-value threshold.
- `FRAUD_DAILY_CUMULATIVE_MINOR` — 24-hour cumulative amount threshold.
- `FRAUD_STRUCTURING_MIN_COUNT` — repeated same-amount count threshold.

### Docker

The fraud service is included in Compose at `http://localhost:8001`; its database is
persisted in the `fraud_data` volume.

## Tests added

Unit tests cover rapid velocity, cumulative amounts, repeated similar amounts, country
and device changes, duplicate event handling, and conflicting transaction ID reuse.

## Important limitations

This is an explainable demonstration baseline, not a trained ML model or production
fraud detection system. Repeated equal amounts are only a pattern signal; no conclusion
about intent or illegality is made. Device and country values must be collected from
trusted server-side telemetry and validated. SQLite and a process-local lock are suitable
for local demonstration only; production should use a shared, horizontally scalable
event-time store (for example Redis with atomic scripts or a stream processor), durable
event schema contracts, retention controls, partitioning, replay handling and monitoring.

The service is not yet called by the Java transaction orchestrator or fed directly from
Kafka. Integrating it safely requires workload identity, trusted server-derived signals,
timeouts/fallback policy, idempotent event ingestion, and explicit policy governance.
The existing Go risk engine remains the synchronous transfer decision service.
