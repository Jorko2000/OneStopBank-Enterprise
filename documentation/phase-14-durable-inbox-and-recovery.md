# Phase 14 — Durable consumer inbox and duplicate protection

## Delivered
- PostgreSQL inbox keyed by immutable Kafka event ID.
- Consumer claims an event before invoking the worker and completes the inbox
  record before committing the Kafka offset.
- Completed duplicates are acknowledged without repeating the handler.
- Failed handlers release their claim; abandoned PROCESSING rows can be reclaimed
  after a five-minute lease.

## Enable
Apply `data-platform/database/migrations/notification/V1__create_notification_inbox.sql`
to the notification database and configure `INBOX_DATABASE_URL`, for example:

```env
INBOX_DATABASE_URL=postgres://onestopbank:change-me@localhost:5432/onestopbank?sslmode=disable
```

Without this variable the consumer runs in compatibility mode and logs a warning.
Production deployments should require the durable inbox.

## Important delivery caveats
Kafka remains at-least-once. A crash after an external provider accepts a message
but before inbox completion can repeat the side effect. Provider adapters must use
`eventId` as an idempotency key or persist delivery intent in a transactional outbox.
The lease must exceed the maximum handler duration; there is no lease heartbeat yet.
Use the same durable PostgreSQL database across replicas. Define retention/archival
for completed rows. Apply this migration separately from Java service Flyway histories.

## Recovery test plan
1. Process an event and verify one COMPLETED inbox row.
2. Replay the same event ID and verify no second handler invocation.
3. Fail a handler and verify claim release and uncommitted Kafka offset.
4. Kill a worker while PROCESSING; after lease expiry verify reclaim.
5. Simulate provider success followed by process termination and verify provider
   idempotency prevents duplicate delivery.
