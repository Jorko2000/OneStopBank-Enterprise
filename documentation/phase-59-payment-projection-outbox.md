# Phase 59 — Payment event projection and outbox delivery

## Event projection
The Kafka projection worker consumes `banking.payment.events` (configurable with `PAYMENT_EVENTS_TOPIC`). It validates the shared banking event envelope and applies `PAYMENT_POSTED` and `PAYMENT_STATUS_CHANGED` events to the payment operations projection. Inbox insertion, projection upsert, audit insertion and processed marker run in one PostgreSQL transaction. A duplicate event ID is acknowledged without reapplying the projection.

Expected payment event data: `paymentId` (UUID), `paymentReference`, `amountMinor` (positive safe integer), `currency` (three uppercase letters), and `status` (except PAYMENT_POSTED may default to SETTLED). The event aggregate ID is used as paymentId only when data.paymentId is absent.

## Durable inbox
Migration V8 creates `payment_event_inbox`, keyed by event ID. The consumer commits its Kafka offset only after the database transaction completes. If the process fails after database commit but before Kafka offset commit, redelivery is harmless because the inbox key is unique.

## Outbox publisher
`PaymentOperationsOutboxPublisher` polls committed replay commands, claims batches with `FOR UPDATE SKIP LOCKED`, publishes to `banking.payment.commands`, and marks acknowledged messages as published. Migration V9 adds expiring leases to coordinate multiple publisher instances. A crash after broker acknowledgement but before the database mark can cause duplicate delivery; command consumers must deduplicate by eventId. This is at-least-once delivery.

## Configuration
- `DATABASE_URL`: PostgreSQL connection string for the Node projection worker.
- `KAFKA_BROKERS`: Kafka broker list.
- `PAYMENT_EVENTS_TOPIC`: source payment lifecycle topic.
- `PAYMENT_PROJECTION_GROUP`: consumer group.
- `app.payment-operations.replay-topic`: replay command topic (default `banking.payment.commands`).
- `app.payment-operations.outbox-delay-ms`: polling interval (default 1000 ms).

## Run
From `applications/backend/node/kafka-event-bridge`, install dependencies and run `npm run start:projection`. Run the Java transaction service with PostgreSQL and Kafka configured to activate the scheduled outbox publisher.

## Boundaries
The projection consumes the shared event schema and the publisher emits existing replay-outbox payloads; external payment execution remains a separate worker responsibility. Full live Kafka/PostgreSQL integration, Flyway execution and multi-instance failover testing are not claimed here. The Node projection worker requires the Phase 58 operational tables plus migrations V8 and V9.
