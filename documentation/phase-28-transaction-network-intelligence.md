# Phase 28 — Financial Transaction Network Intelligence

## Delivered

### Enriched ledger event contract (version 2)
Posted transfer events now include source and destination account IDs and their customer IDs, in addition to transaction ID, amount, currency and timestamp. The event is written through the existing transactional outbox after the ledger journal entries are created.

### Go transaction graph consumer
The Go fraud analytics consumer now has a second Kafka reader for `banking.transaction.events`. It:
- validates the posted event type and required graph fields;
- persists valid transfer edges to a separate append-only JSONL journal;
- synchronizes the journal to disk before committing the Kafka offset;
- deduplicates by event ID across process restarts;
- retries persistence failures without committing the source offset.

### Network analytics
The graph engine aggregates directed account-to-account relationships, transfer counts, total amount by currency, unique account/customer counts and repeated directed counterparties. It detects directed three-account cycles only where the three edges share a currency.

API:
- `GET /v1/analytics/graph`

### Angular network intelligence
New operator route `/transaction-network` displays:
- an account relationship graph;
- posted transfer, unique account and customer counts;
- repeated directed account relationships;
- three-account circular movement candidates.

## Event schema note

Version 2 of `banking.transaction.posted` adds:
- `sourceAccountId`
- `destinationAccountId`
- `sourceCustomerId`
- `destinationCustomerId`

Older version 1 events do not contain the graph endpoints and are ignored by the graph consumer. Existing compliance consumers can continue deserializing the common fields; unknown JSON fields are ignored by Jackson.

## Important limitations

- This is a directed transaction graph baseline, not a full graph database. Use Neo4j or a scalable graph/columnar store for production traversal and high volume.
- The journal is append-only local JSONL. It requires retention, rotation, backups and monitoring.
- Cycle detection is limited to directed cycles of exactly three accounts. It does not establish beneficial ownership, common control or illicit intent.
- The graph aggregates account IDs and customer IDs from trusted ledger events; it does not infer shared devices or IP addresses.
- A cycle is only an analyst-review signal, not proof of money laundering.
- The graph API shares the local analytics HTTP surface and is not independently protected by Keycloak. Do not expose it to untrusted networks; production requires gateway authentication and authorization.
- Go test execution may be blocked by environment build-cache permissions; Java compilation and Angular build were not verified here.
