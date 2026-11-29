# Quality engineering strategy

| Layer | Tooling | What to verify |
|---|---|---|
| Java unit/integration | JUnit 5, Mockito, Spring Boot Test, Testcontainers | domain invariants, authorization, persistence, Kafka contracts |
| Go | `go test ./...`, race detector | idempotency, concurrency, event parsing, risk scoring |
| Python | pytest, httpx | scoring boundaries, API validation, deterministic fixtures |
| Frontend | Vitest, Testing Library, Playwright, Cypress | accessible forms, customer journeys, role-gated operations |
| API contracts | OpenAPI + protobuf compatibility checks | schema compatibility and error contracts |
| Performance | k6, JMeter | latency, throughput, saturation, soak and recovery |
| Security | Trivy, Gitleaks, dependency review, OWASP ZAP | image/dependency risks, secrets, common web flaws |

Never load-test production banking systems without written authorization, a test environment, synthetic data, rate limits and an agreed rollback plan. Performance thresholds in sample scripts are starter gates, not measured SLOs.
