# Phase 37 — Shared banking data layer and real-time events

## Scope

Phase 37 adds one event envelope shared by the JavaScript, React/TypeScript and Angular clients, plus an authenticated Server-Sent Events (SSE) stream on the Node.js Banking BFF. The BFF accepts service-originated events through a separate internal endpoint and fans them out only to the matching Keycloak subject. A subject of `*` is a reserved broadcast and must be restricted to non-sensitive operational notices.

## Event contract

The canonical JSON Schema is `shared/events/banking-event.schema.json`.

Supported event types:

- `ACCOUNT_BALANCE_CHANGED`
- `TRANSACTION_STATUS_CHANGED`
- `RISK_REVIEW_CREATED`
- `PAYMENT_POSTED`

Example internal ingestion request:

```http
POST /internal/v1/events
Content-Type: application/json
X-Event-Ingest-Token: <service-to-service-secret>

{
  "eventType": "TRANSACTION_STATUS_CHANGED",
  "subject": "<keycloak-subject>",
  "aggregateId": "transaction-123",
  "data": { "status": "POSTED" }
}
```

The endpoint returns `202 Accepted` after in-memory fan-out. It is not a durable event store.

## Client integration

- Vanilla JavaScript uses `src/events/banking-events.js` and refreshes the live status indicator.
- React uses `src/events/banking-events.ts`, authenticated fetch streaming, and TanStack Query invalidation for account/transaction cache keys; transaction events also refresh the visible history.
- Angular uses `BankingEventsService` with an RxJS Observable; risk review and transaction events refresh the operations risk queue.

All clients use `fetch` streaming instead of native `EventSource`, because native EventSource cannot attach the Keycloak bearer token header.

## Security controls

- SSE endpoint requires the existing BFF JWT authentication middleware.
- Event ingestion requires `EVENT_INGEST_TOKEN` in the `X-Event-Ingest-Token` header.
- Event schema validates event type, subject, aggregate ID and timestamp.
- Subscriber filtering uses the authenticated JWT subject; clients cannot select another subject.
- Keep the ingestion endpoint on a private service network and rotate the secret through a secret manager in shared environments.

## Kafka production bridge

The intended durable topology is:

`domain service outbox -> Kafka topic -> authenticated event bridge -> POST /internal/v1/events -> BFF SSE -> browser clients`

The bridge must preserve event IDs, enforce consumer-group semantics, retry transient failures, send poison messages to a dead-letter topic, and only acknowledge Kafka after the BFF has accepted the event. The current repository phase implements the event contract and BFF ingress/fan-out, not the Kafka consumer bridge. No claim of Kafka-to-browser live delivery should be made until that adapter is deployed and tested.

## Operational limitations

- BFF fan-out is process-local and volatile; events are lost on restart and are not replayed to reconnecting clients.
- Multiple BFF replicas do not share subscribers. Use Redis Pub/Sub or Kafka-backed fan-out before horizontal scaling.
- No browser reconnect/backoff loop or event replay cursor is implemented in this phase.
- Event payloads must not include secrets, full account numbers, credentials, or unnecessary personal data.
- End-to-end SSE and Keycloak integration requires a running identity provider and BFF and has not been claimed as tested here.
