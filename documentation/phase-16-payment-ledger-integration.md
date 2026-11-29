# Phase 16 — Payment capture to ledger integration

## Delivered
- Added a ledger HTTP adapter to payment-service.
- Payment capture now posts a ledger transfer from the card's linked account to a
  configured merchant settlement account before marking the payment CAPTURED.
- Uses a deterministic ledger idempotency key derived from payment ID, so retries
  after a timeout/process crash do not create a second ledger posting.
- Stores the linked account ID on the payment record for repeatable capture calls.
- Forwards the authenticated customer's bearer token to the ledger, which applies
  its existing account ownership authorization.

## Configuration
```env
LEDGER_BASE_URL=http://localhost:8083
MERCHANT_SETTLEMENT_ACCOUNT_ID=<existing-ledger-settlement-account-uuid>
```
The configured settlement account must exist, use the same currency, and be
authorized for this transfer under the ledger's current customer/operator policy.
Because the current ledger endpoint enforces source-account ownership, this
customer-token flow is only viable where the settlement account is an eligible
destination and the source is the customer's card-linked account.

## Capture API
`POST /api/v1/payments/{id}/capture` with body `{"amountMinor": 1250}`.
The request forwards the caller JWT to ledger-service and uses the persisted
payment ID to construct the stable ledger idempotency key.

## Important remaining gaps
- Payment authorization still does not create a ledger hold. Card daily spend
  is currently reserved in the card aggregate at authorization.
- Reversal does not release the reserved daily spend.
- Refund does not yet post a reverse ledger movement; this requires a privileged
  merchant-settlement workflow or a dedicated ledger command with strict controls.
- Payment DB update and ledger posting are not one distributed ACID transaction.
  The deterministic ledger idempotency key makes capture retry-safe, but a durable
  capture state machine/outbox and reconciliation worker are still needed.
- Merchant settlement account ownership and currency are not verified by payment
  service; configure only controlled test accounts.
- No acquiring processor, network tokenization, PAN/CVV or card-network settlement
  is implemented.
