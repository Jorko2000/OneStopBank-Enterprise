# Phase 42 — Performance Engineering and Scalability

## Scope

This phase adds repeatable performance-test scenarios, a JMeter baseline plan, PostgreSQL diagnostics, Redis cache guidance, and a capacity-planning procedure. It does not claim measured throughput or production capacity: no live environment was available for benchmark execution.

## Test scenarios

| Scenario | Tool | Purpose | Default profile |
|---|---|---|---|
| BFF ramping load | k6 | Validate liveness under gradually increasing concurrency | 1 → 50 VUs |
| Transfer load | k6 | Exercise authenticated transaction endpoint with unique idempotency keys | 1 → 8 iterations/s |
| Soak | k6 | Detect long-running latency/error/memory degradation | 10 VUs, 30 minutes |
| BFF baseline | JMeter | Repeatable HTTP health baseline | 25 threads, 60-second ramp |

Thresholds are initial engineering guardrails, not contractual SLAs. Calibrate them against a representative staging deployment and business requirements.

## Running k6

```bash
# BFF health ramp
k6 run -e BFF_BASE_URL=http://localhost:8091 tests/performance/k6/api-load.js

# Transfer workload — use dedicated test accounts only
ACCESS_TOKEN=... SOURCE_ACCOUNT_ID=... DESTINATION_ACCOUNT_ID=... \
  k6 run -e TRANSACTION_BASE_URL=http://localhost:8084 tests/performance/k6/transfer-load.js

# Soak
k6 run -e BFF_BASE_URL=http://localhost:8091 -e VUS=10 -e DURATION=30m tests/performance/k6/soak.js
```

PowerShell example:

```powershell
$env:ACCESS_TOKEN='...'
$env:SOURCE_ACCOUNT_ID='...'
$env:DESTINATION_ACCOUNT_ID='...'
k6 run -e TRANSACTION_BASE_URL=http://localhost:8084 tests/performance/k6/transfer-load.js
```

Never use real customer accounts or production payment rails for load testing. Ensure test accounts have bounded balances and the test environment cannot reach real external payment networks.

## Running JMeter

```bash
jmeter -n -t tests/performance/jmeter/health-load.jmx -JBFF_HOST=localhost -JBFF_PORT=8091 -l results/health-load.jtl -e -o results/jmeter-report
```

## Database tuning

Use `data-platform/database/performance/pg-statements.sql` to inspect expensive normalized statements after enabling `pg_stat_statements`. Use `EXPLAIN (ANALYZE, BUFFERS)` with representative data in staging. Do not add indexes without query-plan evidence.

## Redis cache strategy

- Cache only read models that can tolerate bounded staleness; never cache ledger writes or authorization decisions.
- Use explicit key namespaces, schema/version prefixes, TTLs, and bounded values.
- Invalidate account/transaction read-model keys from committed domain events, not before database commit.
- Apply single-flight/request coalescing for expensive cache misses and jitter TTLs to reduce stampedes.
- Treat Redis as an optimization: every cache miss must safely fall back to the authoritative service/database.
- Do not place access tokens, secrets, full card data, or unnecessary personal data in cache keys or values.

## Capacity-planning procedure

1. Define business workload mix and target SLOs.
2. Run smoke, baseline, ramp, stress, and soak tests separately.
3. Record throughput, p50/p95/p99 latency, error rate, CPU, memory, GC, DB pool saturation, lock waits, Kafka lag, Redis latency and cache hit ratio.
4. Identify the first saturated dependency before increasing replicas.
5. Change one variable at a time and rerun the same workload.
6. Publish measured environment, commit SHA, test parameters, raw results and limitations with every benchmark.

## Known limitations

- No benchmark was executed against a live deployment in this phase.
- k6 and JMeter are external test-runner dependencies and are not bundled.
- Transfer load testing requires valid Keycloak access tokens and isolated test accounts.
- The SQL diagnostic script requires `pg_stat_statements` to be preloaded by PostgreSQL configuration.
- Kubernetes autoscaling and real cache implementation remain separate deployment/application work; this phase provides measurement scenarios and safe operating guidance rather than inventing capacity figures.
