# Phase 10 — Resilience and observability

## Delivered

### Approved-transfer recovery workflow
- `GET /api/v1/operations/recovery-queue?page=0&size=30` lists transfers left in `APPROVED`.
- `POST /api/v1/operations/approved-transfers/{id}/recover` replays an approved transfer to the ledger.
- Recovery is restricted to `BANK_OPERATOR` and `ADMINISTRATOR`.
- The original ledger idempotency key and original transfer payload are reused. The ledger remains the duplicate-posting safety boundary.
- A successful recovery records a `RECOVERY_POSTED` review audit event and advances the transfer to `COMPLETED`.
- The Angular operations console now includes a Posting recovery screen.

### Concurrent update protection
- Added JPA optimistic locking (`@Version`) to the transaction aggregate.
- Flyway migration `V5__transfer_optimistic_version.sql` adds the version column.
- Concurrent updates are detected instead of silently overwriting each other.

### Metrics and health endpoints
- Added Micrometer Prometheus registry to ledger and transaction services.
- Exposes Actuator health, info, metrics and Prometheus endpoints.
- Health probes are enabled.
- Prometheus scrape configuration now includes both Java services.

## Recovery procedure
1. Sign in to the Angular operations console as a BANK_OPERATOR or ADMINISTRATOR.
2. Open Posting recovery.
3. Inspect the approved transfer reference, amount, customer and transaction ID.
4. Trigger replay.
5. Verify the transaction's final state and corresponding ledger entry/history.

The recovery endpoint does not allow arbitrary payload changes; it reuses the stored transfer intent. A repeated replay uses the same idempotency key.

## Important limitations
- Recovery is operator-triggered, not an autonomous scheduled worker. A production deployment should add a durable scheduler/worker with database row claiming (`FOR UPDATE SKIP LOCKED` or lease columns), bounded retries, exponential backoff, alerting, and a dead-letter/manual exception state.
- Recovery currently uses the operator's Keycloak bearer token to call the ledger. Production should use a dedicated confidential service identity with client credentials, audience restrictions, and narrowly scoped service roles.
- If the ledger commits but the HTTP response is lost, a replay should return the existing ledger transaction because the same idempotency key is reused. Verify this behavior with integration tests against PostgreSQL before production use.
- An optimistic-lock conflict should be surfaced and retried by a controlled workflow; no automatic retry policy is included.
- Prometheus scrape targets assume the Java services run on the host and are reachable from Docker via `host.docker.internal`. Linux deployments may need `host-gateway` mapping or container-network service names.
- The current audit event for recovery is written after the ledger response is received. A process crash between ledger commit and transaction-service audit persistence can leave the ledger posted while the transaction remains APPROVED; idempotent replay resolves the payment state, but cross-service audit correlation still needs a durable event/outbox design.
- Rate limiting, distributed tracing, service-to-service client credentials, Kubernetes/Helm, Terraform production modules, and full CI/CD promotion remain future work.
- Maven and browser build tools were not executed in this environment. Run `mvn test` in both Java services and `npm ci && npm run build` in the Angular app before relying on the implementation.
