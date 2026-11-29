# Phase 3: Kafka Event Integration

## First event

`banking.transaction.posted` is emitted after the ledger has committed a transfer.

Required envelope fields:
- eventId
- eventType
- eventVersion
- correlationId
- transactionId
- reference
- currency
- amountMinor
- status
- occurredAt

## Consumers to implement next

1. Go notification engine: customer-facing transaction notification.
2. Go reconciliation engine: compare ledger postings against payment records.
3. Python analytics consumer: build derived reporting projections.
4. Audit consumer: persist a durable business audit trail.

Consumers must tolerate duplicate delivery, reordering across different keys, retries,
schema evolution and poison messages.
