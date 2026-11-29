# Phase 23 — Event-driven AML monitoring and suspicious activity reporting

## Delivered

### Kafka transaction-event ingestion

The compliance service now consumes `banking.transaction.events` with consumer group
`onestopbank-compliance`. It accepts the ledger's `banking.transaction.posted` event
contract and runs the existing AML rules when a posted transaction arrives.

- Record-level acknowledgement; offsets advance after listener processing succeeds.
- PostgreSQL `compliance_event_inbox` records event IDs in the same database transaction
  as alert creation to suppress duplicate deliveries.
- Unknown event types are recorded in the inbox and ignored.
- Listener failures are retried three times with a one-second fixed backoff, then routed
  to `banking.transaction.events.compliance-dlq`.
- Compose configures Kafka bootstrap, topic, group and DLQ names.

**Important identity limitation:** the current ledger `TransferPostedEvent` contains the
transaction ID, reference, currency, amount and event metadata, but not the customer ID.
The compliance consumer therefore assigns `customerId=UNKNOWN` when it receives that
current event shape. This deliberately creates a `KYC_NOT_VERIFIED` alert for analyst
review rather than treating an uncorrelated transaction as cleared. A future event
contract should include a privacy-reviewed customer reference (or a secure lookup key)
and a schema version migration. Do not publish names, identity documents or other
unnecessary personal data to Kafka.

### Durable consumer idempotency

`compliance_event_inbox.event_id` is a primary key. The inbox insert and alert evaluation
execute in one service transaction. A redelivery after a successful commit is ignored.
If processing fails, the transaction rolls back and Kafka can retry. DLQ routing is a
recovery path for poison messages; it requires production topic provisioning, ACLs,
retention and operational replay controls.

### Suspicious Activity Report (SAR) draft workflow

- Create one draft per AML alert.
- Workflow: DRAFT -> IN_REVIEW -> APPROVED -> SUBMITTED.
- DRAFT and IN_REVIEW can also be REJECTED.
- All workflow transitions require a narrative and are audit logged.
- `SUBMITTED` is an internal workflow marker only; there is no regulator filing API,
  e-filing integration, or jurisdiction-specific SAR/STR export.

### New API routes

- `POST /api/v1/compliance/sar` — create a draft from an AML alert.
- `GET /api/v1/compliance/sar` — list recent SAR drafts.
- `POST /api/v1/compliance/sar/{id}/review` — advance or reject a draft.
- Kafka listener consumes `banking.transaction.events` automatically.

### Angular updates

The compliance workspace now has a SAR drafts tab, with actions to send drafts for review,
approve, reject, and record the internal submitted state. The interface explicitly
discloses that marking submitted does not file with a regulator.

## Local operation

Run `docker compose up -d --build compliance-service` with Kafka, PostgreSQL and Keycloak
available. Check `http://localhost:8087/actuator/health` and inspect the consumer group
`onestopbank-compliance` in Kafka UI.

## Remaining production requirements

- Add customer reference to the ledger event schema or secure transaction-to-customer lookup.
- Use schema registry/compatibility rules and event contract tests.
- Provision the compliance DLQ explicitly with appropriate replication, retention and ACLs.
- Add DLQ inspection, redrive tooling and operational ownership.
- Add risk-based velocity/structuring patterns using a reliable event-time window store.
- Implement jurisdiction-specific report templates, maker-checker separation, immutable
  evidence retention and actual regulator filing only after legal/compliance approval.
- Screening still has no sanctions/PEP provider. A NOT_CONNECTED screening result is not
  a clearance.
- Validate KYC and SAR retention, encryption, access logging, privacy and deletion policies.
