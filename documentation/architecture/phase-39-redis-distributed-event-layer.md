# Phase 39 — Redis-backed distributed event layer

## Objective

Replace the BFF's process-local-only event fan-out with Redis-backed cross-replica delivery while retaining the local EventEmitter as the per-process SSE subscriber registry.

## Flow

1. The Kafka event bridge submits a validated event to `POST /internal/v1/events` with the private ingest token.
2. The BFF validates the payload and sends it to `RedisEventBus`.
3. Redis `SET NX EX` claims the event ID for a seven-day deduplication window.
4. Accepted events are appended to `onestopbank:banking-events:stream` (approximate MAXLEN 100,000) and published on `onestopbank:banking-events`.
5. Every BFF replica subscribed to the channel receives the event and fans it out to matching authenticated SSE clients.
6. Duplicate event IDs are acknowledged without a second publish.

## Configuration

- `REDIS_URL`: authenticated Redis connection URL.
- `REDIS_REQUIRED=true`: fail startup if Redis is not configured and return 503 readiness when Redis is unavailable.
- `REDIS_REQUIRED=false`: permits process-local demo mode when `REDIS_URL` is absent.
- Redis is configured with AOF `appendfsync everysec` in Compose. Use a managed Redis deployment with TLS, ACLs, backups and private networking outside local development.

## Operational behavior

- `/health/ready` probes Redis when configured and reports `503` when Redis is required but unavailable.
- Redis Streams retain a bounded event journal; Pub/Sub provides low-latency fan-out to connected BFF replicas.
- Event IDs are deduplicated for seven days. Re-delivery after expiry can be accepted again.
- The stream is bounded to approximately 100,000 entries and is not yet exposed as a client replay API.
- Pub/Sub messages are not replayed to replicas that were disconnected. A future consumer-group/replay phase should read the stream using durable per-consumer offsets and reconcile missed messages.
- A process crash between the dedupe-key write and stream append can leave an event marked as seen without a stream record. A Lua transaction/script or Kafka consumer offset coordination is required to close this failure window before high-assurance production use.
- Browser SSE reconnect uses the existing event IDs, but automatic replay from Redis is not implemented in this phase.

## Security

Redis is not exposed as a browser-facing service. BFF SSE remains protected by the existing OIDC JWT middleware. Event ingestion remains protected by the private `EVENT_INGEST_TOKEN`. Do not use the sample Redis password or event token outside local development.

## Local run

```bash
# Start Redis with AOF persistence
 docker compose up -d redis

# Start the BFF with Redis required (after configuring its OIDC environment)
cd applications/backend/node/banking-bff
REDIS_URL=redis://:local_redis_only_change_me@localhost:6379 REDIS_REQUIRED=true npm run dev
```

For PowerShell, set environment variables with `$env:REDIS_URL=...` and `$env:REDIS_REQUIRED='true'` before `npm run dev`.

## Verification status

Static source/configuration validation is performed for this phase. Live Redis failover, multi-replica SSE fan-out, load testing and TypeScript compilation must be run in an environment with dependencies and Docker available; they are not claimed as passed here.
