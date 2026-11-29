# Phase 53 — Payment orchestration, routing and reliable delivery

## Scope
Adds deterministic route selection, bounded exponential retry policy, a circuit-breaker state machine, maker-checker approval validation and transactional-outbox event metadata.

## Routing
`PaymentRoute` declares adapter, supported currencies, amount bounds, priority and enabled status. `PaymentRouter` selects the compatible route with the lowest numeric priority, then route ID for stable tie-breaking. No compatible route fails closed.

## Resilience
`RetryPolicy` bounds attempts and delay growth. `CircuitBreaker` implements CLOSED, OPEN and HALF_OPEN states using caller-supplied instants. Clustered deployments need shared breaker state or a gateway-level implementation.

## Approval
`PaymentApproval` enforces maker/checker separation and a rejection reason. `requireApproved` checks outcome and authorized checker membership. Production identity and entitlements must come from trusted authenticated claims, not request payloads.

## Outbox
`PaymentOutboxEvent` carries stable event identity and retry metadata. Migration V5 creates a JSONB outbox with dispatch indexes and lease fields. Publishers should claim rows transactionally (for example `FOR UPDATE SKIP LOCKED`), publish with event ID as deduplication key, then mark published after broker acknowledgement. Delivery is at-least-once; consumers must be idempotent. This phase adds metadata/schema, not a live broker publisher.

## Validation boundaries
JUnit tests cover routing, no-route failure, retry bounds, breaker transitions, maker-checker controls and outbox retry identity. Live adapters, Kafka publishing, database concurrency, authorization integration and end-to-end payment execution are not claimed. No SWIFT or payment-scheme certification is implied.
