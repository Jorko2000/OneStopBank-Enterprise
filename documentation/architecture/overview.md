# Architecture Overview

## Context and boundaries

OneStopBank is a learning and demonstration platform. It models a digital bank's
customer experience and internal banking capabilities without connecting to real
bank rails or holding real customer funds.

## Bounded contexts

| Context | Owning service | Data authority |
|---|---|---|
| Identity | identity-service | identity database / Keycloak |
| Customer | customer-service | customer profile database |
| Accounts | account-service | account and account status data |
| Ledger | ledger-service | journal entries and posting records |
| Payments | payment-service | payment orders and lifecycle |
| Transactions | transaction-service | transfer orchestration state |
| Risk | Go risk-engine | risk decision records |
| Fraud intelligence | Python fraud-ml-service | model outputs and features |
| Notifications | Go notification-engine | delivery attempts |
| Analytics | Python / ClickHouse | derived read models |

Each service owns its schema and database credentials. Cross-service writes are
prohibited. Cross-domain changes use APIs or versioned events.

## Ledger invariants

- Every posted journal transaction has at least two lines.
- Sum(debits) equals sum(credits) for each currency and journal transaction.
- Journal lines are immutable after posting; corrections use compensating entries.
- Account balance changes and journal posting commit atomically.
- Idempotency keys are unique within a defined caller/customer scope.
- A transfer cannot post if available funds or configured limits are insufficient.

## Transfer lifecycle

`RECEIVED -> VALIDATING -> RISK_REVIEW -> APPROVED -> POSTED -> COMPLETED`

Alternative terminal or review states include `REJECTED`, `FAILED`, `CANCELLED`
and `MANUAL_REVIEW`. State transitions are validated and persisted.

## Messaging guarantees

Kafka is treated as at-least-once delivery. Producers use an outbox written in the
same database transaction as the business change. Consumers persist processed event
identifiers or use unique business constraints to make processing idempotent.
Ordering is guaranteed only within a partition, so partition keys are chosen around
the aggregate whose ordering matters (for example, account ID).

## Go service role

Go services handle bounded concurrent work such as risk-signal aggregation,
reconciliation batches and notification delivery. They use context deadlines,
bounded worker pools, backpressure, graceful shutdown and explicit retry policies.
They do not bypass the Java ledger's posting rules.

## Consistency

Strong consistency is required inside a ledger posting transaction. Cross-service
workflows use explicit state machines, durable messages and compensating actions.
Analytics and dashboards consume eventually consistent projections.
