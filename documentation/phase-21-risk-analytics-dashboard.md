# Phase 21 — Risk analytics and operations dashboard

## Delivered

### Transaction service analytics API

`GET /api/v1/operations/risk-analytics`

Restricted to RISK_ANALYST, ADMINISTRATOR, and COMPLIANCE_OFFICER roles. The endpoint
aggregates persisted risk decisions from the last 24 hours and returns:
- Evaluation count.
- Manual-review, step-up, and rejection counts.
- Average risk score.
- Score buckets: 0–19, 20–39, 40–59, 60–79, 80–100.
- Decision distribution.

The aggregation is derived from the durable risk-decision audit table, not synthetic
or hard-coded sample data.

### Angular operations console

- Added a Risk analytics workspace with evaluation KPIs and score distribution bars.
- Added a View case file action to each manual-review item.
- Case file view displays risk-decision history, model/policy versions, reason codes,
  and human analyst actions.

### Grafana and Prometheus

- Added a provisioned Grafana dashboard named `OneStopBank · Risk Operations`.
- Panels show risk event publish counts/failures, publishing rate, transaction API
  5xx rate, and JVM heap usage.
- Added Prometheus alerts for outbox publishing failures and transaction-service
  unavailability.
- Docker Compose mounts dashboard provisioning and alert rules.

## Local access

- Angular operations console: `http://localhost:4200`
- Grafana: `http://localhost:3001`
- Prometheus: `http://localhost:9090`

## Limitations

The risk analytics endpoint currently reads and aggregates the last 24 hours of audit
rows in application memory. For large volumes, replace this with database-side
aggregations and bounded time-window parameters. The Grafana dashboard depends on
the transaction service being scraped and on the custom Micrometer counters being
registered. It does not yet include Kafka consumer lag, DLQ volume, model drift,
false-positive rate, analyst SLA, or a streaming analytics store. No synthetic values
are generated when the database has no events.
