# Phase 27 — Real-time Fraud Intelligence Dashboard

## Delivered

### Kafka-fed analytics
The Go `fraud-stream-consumer` now persists valid risk decision events to an append-only JSON Lines journal. It deduplicates by event ID and synchronizes each append to disk before committing the Kafka source offset. If persistence fails, the source offset is retained for retry. Replayed Kafka messages are harmless to the aggregate counts.

### Analytics API
- `GET /health`
- `GET /v1/analytics/risk`

The aggregate endpoint returns total events, decision distribution, score buckets, average score, high-risk count and the latest 20 decision summaries. Recent summaries intentionally exclude transaction IDs and customer identifiers.

### Angular operations dashboard
New route `/fraud-intelligence`, protected by the existing authenticated operator guard. The dashboard displays event volume, high-risk count, average score, score distribution, decision distribution and recent decision metadata.

### Local deployment
The consumer exposes port 8090 and persists its journal in the `fraud_analytics_data` Docker volume. Configure:
- `FRAUD_ANALYTICS_JOURNAL` (default `/var/lib/onestopbank-analytics/events.jsonl`)
- `ANALYTICS_HTTP_ADDR` (default `:8090`)

## Operational semantics and limitations

- The journal is a local append-only JSONL demo store, not a horizontally scalable analytical database. Use ClickHouse/PostgreSQL or a managed stream processor for production scale.
- Kafka is at-least-once. Event ID deduplication makes aggregate counting idempotent across replay; malformed events continue to the configured DLQ.
- The analytics HTTP endpoint is intended for the local operations UI and exposes aggregate risk metadata. It does not independently validate Keycloak JWTs. Do not expose port 8090 to untrusted networks; production must put it behind an authenticated API gateway or implement JWT validation at the service.
- The JSONL journal is not compacted; retention, rotation, backup and recovery procedures are required.
- No geospatial heatmap or cross-account relationship graph is inferred because the event contract currently lacks trusted geographic or relationship data.
- Go tests and Angular production build could not be run if dependency downloads/toolchains are unavailable; validation status is recorded separately.
