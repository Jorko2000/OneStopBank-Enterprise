# Phase 69 — End-to-End Banking Integration

## Objective
Introduce an explicit orchestration boundary for a customer transfer, coordinating account validation, fraud assessment, compliance screening, ledger reservation/posting, payment execution, lifecycle event publication and customer notification through ports.

## Workflow
1. Validate transfer identity, currency, positive minor-unit amount and distinct source/beneficiary accounts.
2. Resolve idempotency key and request fingerprint.
3. Validate accounts and transfer eligibility.
4. Obtain fraud decision. REVIEW and DECLINE stop before funds reservation.
5. Obtain compliance decision. REVIEW and BLOCK stop before funds reservation.
6. Reserve funds in the ledger.
7. Execute the payment through the payment adapter.
8. Post the ledger transfer.
9. Publish `PAYMENT_SETTLED` and notify the customer.
10. On failure before ledger posting, attempt to release the reservation. A failed compensation is surfaced as `COMPENSATION_REQUIRED`.

## Implementation
`BankingPaymentWorkflow` defines framework-independent service ports so production adapters can be implemented using HTTP/gRPC, Kafka and PostgreSQL without coupling domain orchestration to transport. The event schema is in `api-contracts/events/banking-payment-workflow-event.schema.json`.

## Important integration boundary
This phase supplies a tested orchestration coordinator and event contract, not a live cross-service deployment. Port implementations are not wired to actual account, fraud, compliance, ledger, payment, Kafka or notification processes here. In particular, the in-memory test harness is not a production idempotency store. A production implementation must persist idempotency claims and workflow state, use transactional outbox/inbox patterns, enforce per-payment state transitions, and make ledger reservation/posting idempotent.

## Failure and recovery semantics
Fraud/compliance review or block results stop before reservation. Payment gateway failure attempts reservation release. If release fails, the workflow reports `COMPENSATION_REQUIRED` for operations recovery. Once ledger posting succeeds, a later event/notification failure must not release funds; event delivery and notification should be retried from durable outboxes. The reference coordinator keeps this distinction explicit.

## Validation
JUnit tests cover successful orchestration, idempotent repeat execution, fraud review, compliance block, payment failure with reservation release and failed compensation. Full Maven execution and live infrastructure integration are not claimed unless run in the target environment.
