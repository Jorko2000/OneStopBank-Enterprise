# Phase 52 — Payment Messaging & Settlement Reconciliation

## Scope
This phase adds treasury-side domain foundations for cross-bank payment instructions, ISO 20022-style message envelopes, payment lifecycle control, acknowledgements and settlement reconciliation.

## Domain components
- `PaymentInstruction`: validates debtor/creditor identity, BIC-shaped agent identifiers, supported currency, positive minor-unit amount and execution timestamp.
- `PaymentMessage`: records a message type, supported PACS-style format label and SHA-256 payload digest. The payload itself is deliberately not stored in this domain record.
- `PaymentLifecycle`: enforces explicit state transitions from draft through validation, queueing, dispatch and acknowledgement/rejection/failure.
- `PaymentAcknowledgement`: normalizes accepted, rejected and pending responses; rejection requires a reason code.
- `SettlementReconciliation`: classifies matched, mismatched, missing and duplicate settlement references.

## Persistence
Flyway `V4__payment_messaging_and_settlement_reconciliation.sql` adds payment instructions, message envelopes, append-only state events, acknowledgements and reconciliation results. Unique references and indexes support deduplication and operational queues.

## Security and operational guidance
- Store only account references and minor-unit amounts in these domain records; do not store PAN, CVV, PIN or online banking credentials.
- Store raw network payloads encrypted with strict retention and access controls if an adapter requires them; retain the digest for integrity checks.
- Keep network calls behind an adapter boundary with mTLS, signing, certificate rotation, allowlisted endpoints, timeouts and bounded retries.
- Treat external delivery as at-least-once. Use stable instruction/message references and idempotent ingestion; never infer settlement from a transport-level ACK.
- Reconcile against authoritative statement/clearing records and route mismatches to an exception workflow.

## Limitations
This is a SWIFT-style / ISO 20022-inspired domain foundation, not a certified SWIFT interface, live payment rail, bank connectivity implementation or full ISO 20022 XML schema validator. BIC-shaped identifiers are syntactically checked only by nonblank validation in the Java model; external directory validation is not implemented. The migration and JUnit tests require PostgreSQL/Maven execution in a configured environment, which has not been performed as part of this phase.
