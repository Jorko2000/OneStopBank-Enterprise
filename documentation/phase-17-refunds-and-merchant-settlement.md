# Phase 17 — Refund ledger posting and merchant settlement preparation

## Delivered
- Refunds now post an idempotent reverse-direction ledger transfer from the
  configured merchant settlement account back to the customer's card-linked account.
- Refund ledger idempotency key includes payment ID and cumulative refunded amount,
  so a retry after a successful ledger post reuses the same key.
- Added merchant settlement batch preparation for a merchant and UTC date range.
- Batch totals summarize captured and refunded minor units and persist a PREPARED
  settlement record with a unique merchant/period constraint.
- Added role-protected settlement prepare/list APIs and a Flyway migration.

## APIs
- `POST /api/v1/payments/{id}/refunds` (authenticated customer; ledger transfer)
- `POST /api/v1/operations/settlements` (BANK_OPERATOR, ADMINISTRATOR, COMPLIANCE_OFFICER)
- `GET /api/v1/operations/settlements/{merchantId}` (same roles)

Example settlement request:
```json
{"merchantId":"merchant-001","periodStart":"2026-11-01","periodEnd":"2026-11-30"}
```

## Important settlement limitations
This phase prepares a settlement statement only. It does not initiate external bank
payouts, reserve settlement funds, or mark batches paid. Totals are based on payment
creation time falling in the requested UTC period, not capture/refund event timestamps.
For production, persist separate capture/refund operations with timestamps and IDs,
include only unbatched operations, reconcile processor statements, and use a
transactional outbox for payout instructions. Repeated period requests return the
existing batch and do not refresh its totals.

## Financial controls still required
- Merchant settlement account balance and ownership verification.
- Durable capture/refund state machine and reconciliation of cross-service partial failures.
- Dedicated authorization holds and release accounting.
- Atomic reservation of daily card spend under concurrent authorizations.
- External processor/acquirer integration and compliance controls.
