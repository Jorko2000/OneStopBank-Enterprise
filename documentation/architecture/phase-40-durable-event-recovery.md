# Phase 40 — Durable event recovery and browser replay

## Objective

Close the event-loss window in the Redis publish path and allow authenticated SSE clients to resume from their last Redis Stream cursor after reconnecting.

## Atomic event acceptance

`RedisEventBus.publish` now runs one Redis Lua script that:

1. Checks the event-ID deduplication key.
2. Appends the serialized event to the bounded Redis Stream.
3. Stores the deduplication marker with its TTL and the stream entry ID.
4. Publishes a Pub/Sub envelope containing the stream ID and payload.

These operations execute atomically on the Redis server. A retry after a successful script execution returns `duplicate` and does not append a second stream entry.

## Browser replay

- Live SSE messages use Redis Stream IDs as their SSE `id` values.
- Browsers can send the standard `Last-Event-ID` header on reconnect.
- The BFF validates the cursor and reads entries strictly after it using `XRANGE`.
- The live Pub/Sub subscription is established before replay begins; live events are queued while replay is in progress and then drained in stream-ID order.
- Duplicate live/replay overlap is suppressed by comparing Redis Stream IDs numerically.
- Replay is bounded to 1,000 events per reconnect to protect BFF memory and response time.
- A replay request without Redis returns `409 EVENT_REPLAY_UNAVAILABLE`; malformed cursors return `400 INVALID_EVENT_CURSOR`.
- If replay fails or exceeds the limit, the server emits `replay.error` and resumes live delivery. Clients should reconnect with backoff and surface replay errors.

## Configuration

No new environment variables are required. Existing `REDIS_URL`, `REDIS_REQUIRED`, Redis stream key and retention settings remain in effect.

## Operational limitations

- Redis Stream retention remains bounded (approximately 100,000 entries). A cursor older than retained history may not be fully recoverable; clients must handle a replay gap and refresh their authoritative account/transaction snapshot.
- The 1,000-event replay limit is deliberate. This implementation reports a replay error rather than attempting an unbounded response.
- Redis AOF `appendfsync everysec` can still lose the most recent writes on abrupt host failure; use managed Redis with suitable persistence, replication, backups and recovery objectives.
- Kafka offset coordination with Redis persistence is not transactional across the two systems. The bridge remains at-least-once; stable event IDs and atomic Redis deduplication reduce duplicate effects.
- All three frontend clients (Vanilla JavaScript, React and Angular) now retain the last SSE event ID, send `Last-Event-ID` on reconnect, refresh the access token for each attempt and use bounded exponential backoff up to 30 seconds. The clients use authenticated Fetch streaming rather than native `EventSource`, so they explicitly manage the cursor.

## Security

SSE remains behind OIDC authentication. Redis is server-side only. Replay is scoped to the authenticated subject using the same subject filter as live events. The cursor is not an authorization credential.

## Verification

The phase adds unit tests for numeric Redis Stream cursor validation and ordering. Full Redis integration, TypeScript build, browser reconnect, replay-gap behavior and multi-replica tests require dependencies and a running Redis instance and are not claimed as completed here.
