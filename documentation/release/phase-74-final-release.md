# Phase 74 — OneStopBank Enterprise 1.0: Final Integration & Release

## Release intent

This is the planned portfolio release boundary for the OneStopBank Enterprise reference platform. It consolidates the project, records reproducible checks, provides interview/demo scenarios, and states the remaining integration work honestly. It is not a declaration of production-bank readiness, regulatory approval, PCI certification, or a live deployment.

## Architecture at a glance

```mermaid
flowchart LR
  C[Customer React / JavaScript] --> B[Banking BFF]
  O[Angular Operations Portal] --> B
  B --> A[Account Service]
  B --> T[Transaction / Payment Services]
  T --> L[Ledger Service]
  T --> F[Fraud Intelligence / ML]
  T --> K[Compliance Service]
  T --> P[Treasury Service]
  T --> E[Kafka Event Bridge]
  E --> N[Notifications / Projections]
  F --> R[(Redis Feature Store)]
  A --> PG[(PostgreSQL)]
  L --> PG
  T --> PG
  P --> PG
  K --> PG
  ID[Keycloak OIDC] -. identity .-> B
  ID -. identity .-> O
  M[Prometheus / Grafana / OpenTelemetry] -. telemetry .-> A
  M -. telemetry .-> T
  M -. telemetry .-> F
```

The diagram represents intended service boundaries and integration architecture. It does not imply that every arrow has been validated end-to-end in a running environment.

## Release contents

- Java services for accounts, ledger, transactions, payments, compliance and treasury.
- Go services for risk, reconciliation, notification and fraud stream processing foundations.
- Python FastAPI fraud rules, feature-store, ML evaluation, governance and serving foundations.
- Node.js/TypeScript banking BFF and Kafka event bridge.
- React and JavaScript customer frontends; Angular operations frontend.
- PostgreSQL migrations, Redis/Kafka integration foundations, event contracts and outbox/inbox patterns.
- Keycloak/OIDC configuration, Kubernetes/Helm/Kustomize, Terraform, CI/CD and observability assets.
- Test suites, runbooks, architecture decisions and phase documentation.

Some technologies are represented by adapters, schemas, deployment templates or reference implementations rather than fully operational external integrations. Check each service README and phase notes before claiming a capability in an interview.

## Reproducible local checks

Run from the repository root:

```bash
./scripts/release-verify.sh
```

The script runs static project validation, API contract validation, Python fraud-service tests, Node Kafka bridge tests, customer JavaScript tests and the Go reconciliation-engine tests when the required tools are available.

Additional environment-dependent checks:

```bash
# Java modules (requires JDK 21 and Maven)
find applications/backend/java -name pom.xml -print
# Run mvn test from each module directory after dependencies are available.

# Frontend builds (requires npm dependencies)
cd applications/frontend/react-customer && npm install && npm run build
cd ../angular-admin && npm install && npm run build

# Infrastructure validation (requires Docker / Helm / kubectl / Terraform)
docker compose config
helm lint platform/helm/spring-service
terraform -chdir=platform/terraform/aws validate
```

These commands are instructions, not recorded successful results. The release-verification script deliberately does not install dependencies or contact external registries.

## Demonstration scenarios

### Scenario A — Customer transfer lifecycle

1. Authenticate through the configured Keycloak realm.
2. Open the customer portal and inspect account balances and activity.
3. Submit a transfer using distinct source/destination accounts and a positive amount.
4. Demonstrate request validation and idempotency-key handling.
5. Trace the intended orchestration: account validation → fraud assessment → compliance screening → ledger reservation/posting → payment execution → lifecycle event → notification.
6. Show the payment operations projection and audit history where the relevant services are running and connected.

Expected explanation: the coordinator and service ports demonstrate the workflow boundary; do not claim a real bank rail or live external settlement unless separately integrated and evidenced.

### Scenario B — Duplicate command and recovery

1. Submit the same command twice with the same idempotency key and payload.
2. Explain the expected stored-result behavior in the worker domain.
3. Reuse the key with a different payload and show that it must be rejected.
4. Inspect the DLQ envelope, source coordinates and payload checksum.
5. Explain authorized replay as a new command identity, preserving the original failed message.

Expected explanation: delivery is at-least-once. Exactly-once external money movement is not claimed; durable business idempotency and reconciliation are required.

### Scenario C — Fraud scoring and governance

1. Score a transaction using the deterministic rules baseline.
2. Run the experimental ML scoring/serving endpoint with a valid model artifact.
3. Compare champion output with challenger shadow output where configured.
4. Record delayed ground truth and inspect retrospective metrics.
5. Submit reference/current feature samples to the PSI diagnostic endpoint.

Expected explanation: current model artifacts and training data are synthetic demo assets. Evaluation scores are not evidence of production fraud accuracy. ML output is decision support and must not independently decline customer payments.

### Scenario D — Operations and audit

1. Search the payment operations queue.
2. Inspect payment detail and lifecycle events.
3. Attempt a replay without an eligible status or sufficient role and show rejection.
4. Submit a reasoned replay request with the expected version.
5. Inspect the audit record and outbox state.

Expected explanation: the outbox publisher and projection consumer are designed for at-least-once delivery; live multi-instance database/broker behavior must be validated in the deployment environment.

## Final verification record

The Phase 74 release verification in this workspace recorded:

- `scripts/validate-project.py`: passed (6 Maven POMs, 22 JSON files, 53 YAML files).
- `testing/contract/validate_contracts.py`: passed.
- Fraud ML service pytest suite: 39 passed.
- Kafka event bridge Node tests: 28 passed.
- Customer JavaScript tests: 9 passed.
- Go reconciliation engine tests: passed.

Not verified in this workspace: all Java Maven/JUnit suites, React and Angular production builds, live PostgreSQL migrations, live Kafka/Redis integration, Docker image builds, Helm/Kubernetes deployment, Terraform cloud provisioning, Keycloak production configuration, browser end-to-end tests, load/chaos testing, external payment rails and regulatory/security certification. Go fraud-stream-consumer and notification-engine tests were blocked by missing go.sum dependency entries; the risk-engine module requested a Go 1.24 toolchain download unavailable in this environment.

## Known release boundaries

- This is a portfolio/reference platform, not a licensed core banking system.
- No real SWIFT, SEPA, card network, acquirer, sanctions provider or external bank connectivity is included as a verified live integration.
- Synthetic fraud data and demo model artifacts are not suitable for real customer decisions.
- Some stores and registries are local or process-local reference implementations; production HA, backup, restore and multi-region behavior remain deployment work.
- Secrets in `.env.example` files are placeholders; production secrets must be injected through a managed secret store.
- Run all environment-specific tests and a security review before any deployment beyond a controlled demo.

## Interview positioning

Present the project as a polyglot enterprise banking reference platform demonstrating service boundaries, Java/Spring domain design, event-driven processing, ledger/payment workflows, idempotency, outbox/inbox, fraud ML lifecycle, observability, security configuration and cloud-native deployment foundations. Be explicit about what is implemented, what is a contract/template, and what has been tested locally.
