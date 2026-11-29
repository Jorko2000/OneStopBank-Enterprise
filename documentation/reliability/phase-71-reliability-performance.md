# Phase 71 — Enterprise Reliability & Performance Engineering

## Deliverables

- Proposed service-level objectives and error-budget policy in `platform/reliability/slo-policy.yml`.
- Downstream timeout, retry, circuit-breaker and bulkhead policy in `platform/reliability/retry-timeout-policy.yml`.
- Failure-mode test matrix in `tests/reliability/failure-mode-matrix.csv`.
- k6 steady-state reliability soak test in `tests/performance/k6/reliability-soak.js`.
- Dependency-free structural validation in `tests/reliability/validate_policies.py`.

## Safety principles

1. Never retry money-movement operations blindly. A retry requires a durable idempotency key and a downstream contract that guarantees safe duplicate handling.
2. If the ledger or payment state cannot be established, fail closed and surface a retryable operational state; do not guess whether money moved.
3. A notification failure must not reverse a settled transfer. Notification delivery is asynchronous and independently retryable.
4. Kafka publication failures must leave outbox records durable. Consumers must deduplicate by stable event ID.
5. Risk-service timeouts must follow an explicit risk policy; they must never silently become an approval.

## Proposed SLOs

The YAML contains initial portfolio targets: 99.9% customer API availability, p99 payment acceptance under 1.5 seconds, p99 fraud scoring under 300 ms, and 99% event freshness under 60 seconds. These are design targets only. Before using them operationally, instrument and validate the exact SLIs, define eligible traffic and exclusions, and collect a representative baseline.

## Running checks

```bash
python tests/reliability/validate_policies.py
k6 run tests/performance/k6/reliability-soak.js
```

Use a dedicated non-production environment and test accounts. Set `BASE_URL`, `VUS`, and `DURATION` as needed. Do not point load tests at production or real customer endpoints.

## Failure injection runbook

For each matrix row: establish a baseline, inject one failure at a time, submit only synthetic test payments, observe service metrics and logs, verify ledger invariants and outbox state, restore the dependency, and document recovery time. Never combine failure injections until individual behavior is understood.

## Limitations

This phase adds policy, scenarios and a k6 test; it does not install or wire Resilience4j into every service, execute chaos experiments, or measure real throughput/latency. No measured performance claim is made. Full service-level integration and live load testing remain required.
