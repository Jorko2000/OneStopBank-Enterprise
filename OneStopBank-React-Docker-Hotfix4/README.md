# OneStopBank Enterprise

A portfolio-grade digital banking platform starter demonstrating enterprise architecture,
Java and Go backend engineering, Python intelligence services, Angular/React frontends,
event-driven integration, Terraform and cloud-native deployment.

> This repository is an educational portfolio system. It is not a real bank, payment
> processor, regulated financial service, or production-ready custody system.

## Architecture at a glance

- **Java / Spring Boot:** identity, customer, account, ledger, transaction, payment,
  card and compliance domains.
- **Go:** risk engine, fraud signal processor, reconciliation, FX rates, notification
  delivery and streaming analytics.
- **Python / FastAPI:** fraud ML, financial forecasting, transaction intelligence and AI assistant.
- **Angular:** employee and administrator console.
- **React + TypeScript:** customer banking portal.
- **Platform:** PostgreSQL, Redis, Kafka, Docker Compose, Kubernetes, Helm, Terraform,
  OpenTelemetry, Prometheus and Grafana.

The first milestone provides a coherent monorepo foundation and runnable local
infrastructure. Service directories are deliberately separated so each service can
be implemented, tested and deployed independently.

## Repository layout

```text
applications/
  backend/java/       Spring Boot service modules
  backend/go/         Go service modules
  backend/python/     FastAPI service modules
  backend/node/       Node.js real-time gateway
  frontend/angular-admin/
  frontend/react-customer/
  frontend/javascript-customer/  Vanilla JavaScript ES2022 customer app
platform/             Kafka, observability and local platform configuration
infrastructure/       Terraform, Kubernetes, Helm and Argo CD
data-platform/        schemas, migrations and pipelines
testing/              test strategy and test assets
documentation/        architecture, ADRs, security and operations
```

## Local prerequisites

- Docker Desktop or Docker Engine with Compose v2
- Java 21+
- Go 1.24+
- Python 3.12+
- Node.js 22+ and npm
- Terraform 1.8+ (for infrastructure work)

## Start local dependencies

```bash
docker compose up -d
docker compose ps
```

Local development endpoints:

| Component | Address |
|---|---|
| PostgreSQL | `localhost:5432` |
| Redis | `localhost:6379` |
| Kafka (host listener) | `localhost:9092` |
| Kafka UI | `http://localhost:8080` |
| Prometheus | `http://localhost:9090` |
| Grafana | `http://localhost:3001` |

Local-only credentials are in `.env.example`. Change them before any shared deployment.
Never commit real credentials, API keys, private keys or production state files.

## First service smoke tests

Go risk-engine:

```bash
cd applications/backend/go/risk-engine
go run ./cmd/server
```

Then:

```bash
curl -i http://localhost:8081/health
curl -i -X POST http://localhost:8081/v1/risk/evaluate \
  -H "Content-Type: application/json" \
  -d '{"transactionId":"demo-001","customerId":"customer-001","amountMinor":50000,"currency":"EUR"}'
```

Python fraud service:

```bash
cd applications/backend/python/fraud-ml-service
python -m venv .venv
# Windows: .venv\Scripts\activate
# macOS/Linux: source .venv/bin/activate
pip install -r requirements.txt
uvicorn app.main:app --reload --port 8001
```

Java service:

```bash
cd applications/backend/java/account-service
./mvnw spring-boot:run
# Windows: mvnw.cmd spring-boot:run
```

## Financial correctness principles

1. The ledger is the authoritative record of posted financial movements.
2. Use integer minor units (e.g. cents) or a rigorously defined decimal representation;
   never binary floating-point for money.
3. A posted transfer creates balanced debit and credit journal lines in one database
   transaction.
4. Idempotency keys are persisted and uniquely constrained.
5. Outbox records are committed in the same transaction as the business change.
6. Consumers are idempotent; Kafka delivery is treated as at-least-once.
7. Risk evaluation, authorization and posting have explicit state transitions.
8. Notifications are emitted only after a durable business outcome exists.

## Suggested implementation order

1. Local platform and service health checks.
2. Identity and customer onboarding.
3. Account service and database migrations.
4. Ledger with double-entry invariants and concurrency tests.
5. Transaction orchestration and idempotency.
6. Kafka outbox/inbox and Go risk services.
7. Angular and React applications.
8. Python intelligence services.
9. Terraform AWS environment, Kubernetes and CI/CD.
10. Security, performance, chaos and operational testing.

See `documentation/architecture/overview.md` and `documentation/adr/` for design rationale.


## Phase 3: Kafka integration

The Java ledger now writes a `banking.transaction.posted` event to a PostgreSQL
transactional outbox in the same database transaction as the journal posting.
A scheduled publisher forwards pending events to Kafka. Delivery is at-least-once;
downstream consumers must deduplicate events.

See `documentation/architecture/outbox-and-kafka.md`.


## Phase 4: Transaction orchestration

A Java transaction-service now coordinates the Go risk-engine and Java ledger-service.
It persists transfer intent and lifecycle state, supports idempotency keys, and exposes
transfer initiation and status lookup endpoints. This is a synchronous orchestration
starter; durable recovery, service authentication and fault-injection tests remain
required before production-like deployment.

## Phase 6 — Identity and frontend foundations
See `documentation/phase-6-identity-and-frontends.md` for Keycloak setup, Angular operations console, React customer portal, and local run instructions. These UIs use sample data and are not yet connected to live banking APIs.

## Phase 7 — Secured API foundations
See `documentation/phase-7-secured-api-integration.md` for JWT-protected Java services, customer-owned account reads, and React-to-ledger API integration. Transfer ownership enforcement and production service identity remain follow-up requirements.

## Phase 8 — Transaction history and secure money movement
See `documentation/phase-8-transactions-and-history.md` for account history, source-account ownership enforcement, transfer status ownership, and the React transfer/history workflows.

## Phase 9 — Enterprise operations and risk management
See `documentation/phase-9-operations-and-risk.md` for role-protected risk review operations, account freeze/unfreeze APIs, audit events, and the Angular operations console.

## Phase 10 — Resilience and observability
See `documentation/phase-10-resilience-and-observability.md` for idempotent approved-transfer recovery, optimistic locking, and Prometheus metrics.

## Phase 11 — Cloud-native deployment foundation
See `documentation/phase-11-cloud-native-platform.md` for Kubernetes, Helm, AWS EKS Terraform, GitHub Actions, Argo CD and OpenTelemetry foundations.

## Phase 12 — Security configuration and event resilience
See `documentation/phase-12-security-and-event-resilience.md` for Kafka DLQ routing and environment-driven CORS configuration.

## Phase 13 — Quality and release engineering

- Performance smoke test: `tests/performance/transfer-smoke.js`
- Security workflow: `.github/workflows/security.yml`
- GHCR release workflow: `.github/workflows/release-images.yml`
- Prometheus alerts: `platform/monitoring/alert-rules.yml`
- Release and rollback runbook: `documentation/phase-13-quality-release-engineering.md`

## Phase 14 — Durable consumer inbox
See `documentation/phase-14-durable-inbox-and-recovery.md` for PostgreSQL-backed event deduplication, processing leases, and recovery validation.

## Phase 15 — Card and payment domain
See `documentation/phase-15-card-and-payment-domain.md` for card controls and payment authorization/capture/reversal/refund APIs. The service is a portfolio domain starter and is not connected to a card network or authoritative ledger yet.

## Phase 16 — Payment ledger integration
Payment capture now posts a deterministic-idempotency ledger transfer to a configured merchant settlement account. See `documentation/phase-16-payment-ledger-integration.md` for setup and limitations.

## Phase 17 — Refunds and merchant settlement
See `documentation/phase-17-refunds-and-merchant-settlement.md` for ledger-posted refunds and merchant settlement batch preparation.

## Phase 18 — Fraud and risk decision platform

Explainable risk scoring, versioned decision policies, device/session/velocity signal support, and reason-coded decisions. See `documentation/phase-18-fraud-risk-decision-platform.md` for policy details and production limitations.

## Phase 19 — Risk investigation and audit

Durable risk-decision history and role-protected investigation case files. See `documentation/phase-19-risk-investigation-and-audit.md`.

## Phase 20 — Risk event streaming

Transactional risk-event outbox, Kafka publishing, Go fraud-event consumer, DLQ handling and publish metrics. See `documentation/phase-20-risk-event-streaming.md`.

## Phase 21 — Risk analytics dashboard

Added risk analytics API, Angular analyst case-file view, Grafana dashboard provisioning, and Prometheus risk pipeline alerts. See `documentation/phase-21-risk-analytics-dashboard.md`.

## Phase 22 — AML & KYC compliance

Added a role-protected compliance service, KYC review workflow, explainable AML alert rules, analyst case management, audit records, and Angular compliance workspace. See `documentation/phase-22-aml-kyc-compliance.md`.

## Phase 23 — event-driven AML and SAR workflow

Compliance now consumes posted ledger events through Kafka with a durable inbox and DLQ retry path, and supports an audited suspicious-activity-report draft workflow. See `documentation/phase-23-event-driven-aml-and-reporting.md`.

## Phase 24 — advanced fraud intelligence

The Python fraud service now maintains persistent transaction history and detects velocity, rapid sequences, cumulative value, repeated similar amounts, new devices and country changes using explainable rules. See `documentation/phase-24-advanced-fraud-intelligence.md`.

## Phase 25 — integrated multi-engine risk orchestration

Java transfer orchestration now combines Go policy risk and Python behavioral risk before ledger posting, records the combined decision through the existing audit/outbox, and fails closed if either engine is unavailable. See `documentation/phase-25-integrated-risk-orchestration.md`.

## Phase 26 — centralized fraud case management

AML alerts now open persistent investigation cases with assignment, escalation, closure, evidence references, investigation notes and audit history. See `documentation/phase-26-fraud-case-management.md`.

## Phase 27 — real-time fraud intelligence

Kafka risk decisions are persisted idempotently by the Go analytics consumer and exposed as aggregate metrics to the Angular `/fraud-intelligence` dashboard. See `documentation/phase-27-real-time-fraud-intelligence-dashboard.md`.

## Phase 28 — financial transaction network intelligence

Ledger version-2 posted events now feed a directed account relationship graph, repeated-counterparty analysis and three-account cycle candidates exposed to the Angular `/transaction-network` dashboard. See `documentation/phase-28-transaction-network-intelligence.md`.

## Phase 29 — graph-based fraud risk scoring

The transaction graph now emits explainable heuristic risk findings for repeated counterparties and same-currency three-account cycles. See `documentation/phase-29-graph-based-fraud-risk-scoring.md`.

## Phase 30 — fraud case integration

Authorized compliance analysts can convert graph risk findings into idempotently keyed AML alerts and fraud investigation cases, with evidence notes and audit records. See `documentation/phase-30-fraud-case-integration.md`.

## Phase 31 — production readiness

Hardened the analytics HTTP boundary, graceful shutdown, container runtime identity, local resource guardrails and operational runbook. See `documentation/phase-31-production-readiness.md`.


# OneStopBank Enterprise — final handover

The planned 32-phase portfolio build is complete. Start with `documentation/phase-32-final-delivery.md` for the architecture map, service inventory, local startup guidance, demo walkthrough, verification record and known limitations.

Useful final checks:
- `python scripts/validate-project.py` — static metadata/configuration validation.
- `bash scripts/smoke-test.sh` — HTTP health checks for services that are running.
- `docker compose config` — validate the local Compose model.


## Phase 33 — Full-stack and polyglot technology expansion

This phase makes the broader stack tangible with runnable Node.js/TypeScript BFF scaffolding, a reusable React/Recharts financial-insights component, Azure AKS + PostgreSQL Terraform baseline, concrete schemas/contracts for Oracle, MongoDB, Redis, Cassandra, ClickHouse and Elasticsearch, optional Compose profiles for the additional stores and messaging brokers, gRPC protobuf, and Playwright/Cypress/k6/JMeter starter suites. See `documentation/phase-33-full-stack-expansion.md`.

### Technology coverage

- **Frontend:** React 19, TypeScript, Vite, Angular, Material UI, Redux Toolkit, TanStack Query, React Hook Form, Zod, Recharts, i18next; Playwright, Cypress and Vitest test layers.
- **Backend:** Java/Spring Boot, Go, Python/FastAPI and Node.js/Express TypeScript BFF.
- **Data:** PostgreSQL (system of record), Redis, Oracle adapter contract, MongoDB, Cassandra, ClickHouse and Elasticsearch projections.
- **Streaming/integration:** Kafka, RabbitMQ, NATS JetStream, Flink deployment design and gRPC protobuf contract.
- **Cloud/platform:** AWS Terraform baseline, Azure AKS/PostgreSQL Terraform baseline, Docker, Kubernetes, Helm, Argo CD.
- **Security/observability:** Keycloak OIDC, Vault integration design, Prometheus, Grafana, OpenTelemetry.

Additional stores are optional profiles, not all mandatory runtime dependencies. The Azure configuration is a baseline and requires a production landing-zone review.


## Phase 34 — JavaScript ES2022 customer application

Added a dedicated vanilla JavaScript customer banking experience alongside React/TypeScript and Angular. It uses native ES modules, Fetch, FormData, AbortSignal timeouts, Intl currency formatting, accessible DOM updates, client-side transfer guardrails, and a Vite build. It integrates with the Node.js BFF health and transfer-validation endpoints. The transfer endpoint remains validation-only; it does not move money.

See `applications/frontend/javascript-customer/README.md` for setup and test instructions. Run its dependency-free unit tests with `npm test` from that directory. The app uses illustrative balances and transaction data, and requires OIDC/JWT enforcement before handling real customer data.

Detailed implementation notes: `documentation/phase-34-javascript-es2022.md`.


## Phase 35 — Shared OIDC security integration

The JavaScript ES2022 customer app now signs in through Keycloak using Authorization Code + PKCE, and the Node.js Banking BFF validates bearer JWTs against the realm JWKS with issuer and audience checks. The BFF exposes a protected session endpoint and a role-gated operations demonstration endpoint. See `documentation/security/phase-35-oidc-bff.md` for Keycloak setup, environment variables and limitations. The transfer endpoint remains validation-only.

## Phase 36 — Unified frontend integration

The JavaScript, React, and Angular applications now use the Node.js Banking BFF as their browser-facing API gateway. The BFF runs on **8091**; the Go fraud analytics service retains **8090**, avoiding a port collision. The gateway has an explicit upstream allowlist for accounts, transactions, compliance, and analytics, verifies JWTs before forwarding, and applies role checks to operations upstreams. See [Phase 36 integration notes](documentation/phase-36-unified-frontend-integration.md) and the [OpenAPI contract](api-contracts/banking-bff-openapi.yaml).

## Phase 37 — Shared real-time banking events

Phase 37 introduces a shared banking event schema and authenticated SSE stream across the JavaScript, React/TypeScript and Angular applications. Service adapters can submit events to the private BFF ingestion endpoint using `EVENT_INGEST_TOKEN`; browser clients receive only events addressed to their authenticated Keycloak subject. See `documentation/architecture/phase-37-realtime-data-layer.md` for the event envelope, Kafka bridge topology and limitations.

**Important:** current fan-out is process-local and volatile. A Kafka consumer bridge, durable replay, multi-replica pub/sub and reconnect/backoff are future hardening work; do not treat the demo SSE hub as a durable event platform.

## Phase 38 — Durable Kafka Event Bridge

The optional `kafka-event-bridge` Node.js consumer validates Kafka banking events and forwards them to the BFF, with bounded retries and topic-specific dead-letter queues. Start Kafka, provision the source/DLQ topics with `scripts/kafka/create-topics.sh`, configure the same `EVENT_INGEST_TOKEN` in the BFF and bridge, then run `docker compose --profile integration up -d --build kafka-event-bridge`. See `documentation/architecture/phase-38-durable-kafka-event-bridge.md` for delivery semantics and limitations. This is at-least-once delivery; the BFF still needs durable event-ID deduplication before production use.

## Phase 39 — Redis-backed distributed event delivery

The Banking BFF can now use Redis Streams plus Pub/Sub to distribute accepted banking events across BFF replicas. Configure `REDIS_URL`; set `REDIS_REQUIRED=true` to make Redis mandatory for startup/readiness. The local EventEmitter remains the per-instance SSE subscriber registry. See `documentation/architecture/phase-39-redis-distributed-event-layer.md` for delivery semantics, failure windows, security and run instructions.

## Phase 40 — Durable event recovery

The Redis event bus now atomically deduplicates, appends to Redis Streams and publishes a Pub/Sub notification using a Lua script. Authenticated SSE clients can resume with `Last-Event-ID`; the BFF replays a bounded window from Redis Streams and reconciles live events arriving during replay. The Vanilla JavaScript, React and Angular clients explicitly retain the cursor, refresh access tokens and reconnect with exponential backoff. See `documentation/architecture/phase-40-durable-event-recovery.md` for behavior, limits and operational guidance.

## Phase 41 — Enterprise observability

The local observability stack now includes Prometheus scrapes for the Banking BFF, Redis Exporter, Kafka Exporter and OpenTelemetry Collector, plus Grafana's **OneStopBank - Platform Health** dashboard. The BFF exposes Prometheus-format HTTP request counters and latency histograms at `/metrics`.

Start the monitoring services with:

```bash
docker compose up -d redis kafka otel-collector prometheus grafana redis-exporter kafka-exporter
docker compose --profile integration up -d --build banking-bff kafka-event-bridge
```

Open Grafana at `http://localhost:3001` and Prometheus at `http://localhost:9090`. See [Phase 41 observability guide](documentation/observability/phase-41-observability-reliability.md) for endpoints, alerts and operational troubleshooting.

## Phase 42 — Performance engineering

Phase 42 adds k6 ramping-load, authenticated transfer-load and soak scenarios, a JMeter BFF health baseline, PostgreSQL `pg_stat_statements` diagnostics, and performance/capacity-planning guidance. See `documentation/performance/phase-42-performance-engineering.md` and `tests/performance/`.

These are executable test assets, not benchmark results. Run them only against an isolated non-production environment with dedicated test accounts. No live load benchmark was executed as part of packaging.


## Phase 43 — Kubernetes scalability

See `documentation/operations/phase-43-kubernetes-scalability.md` for HPA, PDB, health probes, graceful rollout and EKS/AKS overlay instructions.

## Phase 44 — Advanced Security and DevSecOps

- Vault Agent Injector and External Secrets Operator templates: `platform/security/`
- AWS EKS IRSA and Azure AKS Workload Identity service-account templates.
- Kubernetes restricted Pod Security Standards namespace policy.
- Trivy filesystem vulnerability/misconfiguration/secret scanning and CycloneDX SBOM workflow: `.github/workflows/supply-chain-security.yml`.
- Release workflow signs published image digests with keyless Cosign and publishes build provenance attestations.
- Security deployment guide: `documentation/security/phase-44-devsecops-supply-chain.md`.

Local Trivy scan: `./scripts/security/scan-local.sh` (requires Trivy installed).

**Deployment note:** cloud identities, Vault, External Secrets Operator, image-signature admission verification, and cluster policies require environment-specific setup and live validation. Templates intentionally contain placeholders; never commit real credentials.


## Phase 45 — Quality Engineering

See `documentation/quality/phase-45-quality-engineering.md`. Run the shared contract checks with `python testing/contract/validate_contracts.py`; run the full local gate with `bash scripts/quality-gate.sh`.

## Phase 46 — Treasury, FX, savings and merchant settlement domain

A new Java 21 Spring Boot `treasury-service` has been added under
`applications/backend/java/treasury-service`. It introduces currency exponent
metadata, firm FX quote conversion with explicit rate direction and expiry,
ACT/365 simple-interest accrual, merchant settlement fee calculation, and
Flyway schemas for treasury/savings/settlement records.

Start the optional service with:

```bash
docker compose --profile banking-products up -d --build treasury-service
```

The service listens on port `8089`. This phase provides domain calculation
primitives and persistence schema, not an external FX feed or real payout rail.
See `applications/backend/java/treasury-service/README.md` for financial
rounding, security and production limitations.

## Phase 47 — Open Banking integration foundation

The Node.js Banking BFF now exposes sandbox-oriented AIS consent and PIS payment-initiation endpoints, customer-scoped consent/payment reads, idempotency handling, provider webhook HMAC verification, and a PostgreSQL reference schema. See `documentation/architecture/open-banking/phase-47-open-banking.md`.

**Important:** provider authorization, SCA, external bank connectivity, durable SQL persistence, and actual payment execution are not connected. The in-memory route store is demonstration-only; do not use it for real customer data or production payments.

## Phase 48 — Card processing and network acceptance

The payment service now supports explicit card block and close operations in addition to freeze/unfreeze. The database migration adds merchant-terminal references, external network-token references, and card authorization audit schema. See `documentation/phase-48-card-processing-and-network-acceptance.md` for the lifecycle model, PCI-sensitive-data boundary, API additions, and remaining integration work.


## Phase 49 — Merchant acquiring, disputes and clearing

The payment service now includes merchant KYB lifecycle, minor-unit merchant pricing, provider-neutral acquirer routing contracts, chargeback state transitions and clearing reconciliation primitives. See `documentation/phase-49-merchant-acquiring-and-disputes.md`. The associated Flyway migration is `V4__merchant_acquiring_chargebacks_and_clearing.sql`. These are domain and persistence foundations; live acquirer connectivity, merchant HTTP workflows and ledger posting for chargebacks/clearing remain follow-on integration work.


## Phase 50 — Treasury liquidity and financial risk

The treasury service now includes currency-scoped liquidity positions, correspondent nostro/vostro account classification, counterparty limits, dated cash-flow aggregation and net open FX exposure. See `documentation/phase-50-treasury-liquidity-risk.md` and migration `V2__liquidity_risk_and_correspondent_accounts.sql`.

## Phase 51 — Intraday liquidity and funding metrics

Treasury now includes immutable intraday liquidity movement models with
account-scoped idempotency keys, minimum-balance threshold evaluation,
configurable HQLA/outflow stress scenarios, and LCR-/NSFR-style ratio
calculations. Migration `V3__intraday_liquidity_and_funding_metrics.sql` stores
movement, threshold, stress-run and policy-versioned metric snapshots. See
`documentation/phase-51-intraday-liquidity-and-funding-metrics.md` for the
calculation boundaries and validation notes. These are policy-driven domain
primitives, not a certified regulatory reporting implementation or a live
settlement integration.

## Phase 52 — Payment Messaging & Settlement Reconciliation
Added treasury payment instructions, ISO 20022-style PACS message envelope metadata, guarded payment lifecycle transitions, normalized acknowledgements, settlement reconciliation classifications and Flyway migration V4. See `documentation/phase-52-payment-messaging-settlement.md`. These are integration-ready domain foundations, not live SWIFT connectivity or certified payment processing.

## Phase 53 — Payment orchestration and reliable delivery
Added deterministic payment route selection with currency/amount constraints, bounded retry policy, a CLOSED/OPEN/HALF_OPEN circuit breaker, maker-checker approval controls, route-attempt persistence and a transactional-outbox schema. Migration `V5__payment_orchestration_and_outbox.sql` builds on Phase 52 payment instructions. Delivery is designed for at-least-once semantics with consumer deduplication; this phase does not claim live Kafka publishing, external adapter connectivity or payment-scheme certification. See `documentation/phase-53-payment-orchestration.md`.

## Phase 54 — Payment execution and distributed saga foundations
Added an immutable execution state machine with optimistic versioning, request-fingerprint-bound idempotency, reverse-order saga compensation planning, and Flyway migration `V6__payment_execution_and_saga.sql` for execution aggregates, saga steps and audit events. The domain does not itself run Kafka workers or external compensation handlers; see `documentation/phase-54-payment-execution-saga.md`.

## Phase 55 — Distributed payment worker foundations
The Kafka event bridge now uses manual offset commits after forwarding or successful DLQ publication, reducing message-loss risk from premature auto-commit. Added payment command envelope validation, an injected idempotency-store contract, a local test adapter and retry-topic naming helper. Delivery remains at-least-once; the in-memory store is test-only and live Kafka/PostgreSQL worker integration is not claimed. See `documentation/phase-55-distributed-payment-workers.md`.

## Phase 56 — Payment Operations & Control Center
Added an operational payment lifecycle service with guarded state transitions, optimistic version checks, filtered/paginated investigation queries, append-only audit event records, explicitly authorized manual replay, and configurable overdue non-terminal SLA metrics. Tests are under `applications/backend/node/kafka-event-bridge/tests/operations`. The implementation is an in-memory reference service; production requires durable transactional persistence and an authenticated authorization layer. See `documentation/phase-56-payment-operations-control-center.md`.

## Phase 57 — Payment Operations Dashboard
Added a Keycloak-guarded Angular payment control center at `/payment-operations`, with queue filters, summary metrics, payment detail/event history, and reason-required replay requests using optimistic version data. The frontend expects four transaction-service operations endpoints documented in `documentation/phase-57-payment-operations-dashboard.md`; backend endpoint availability and live integration are not asserted by this phase.

## Phase 58 — Payment operations backend
Implemented authenticated, role-restricted payment operations endpoints in the Java transaction service: paginated queue/search, summary metrics, payment detail with audit history, and reason-required manual replay. Replay checks optimistic version and eligible status, then atomically writes the status change, audit event and replay outbox command. Added Flyway migration `V7__payment_operations_backend.sql` and domain tests. The operational table is a projection: a lifecycle-event projection consumer and outbox publisher are still required for automatic population and command delivery. See `documentation/phase-58-payment-operations-backend.md`.

## Phase 59 — Payment event projection and outbox publisher
Added a PostgreSQL-backed Kafka payment lifecycle projection with a durable event inbox, atomic projection/audit updates and duplicate-event handling. Added a scheduled Java replay-outbox publisher using PostgreSQL `SKIP LOCKED` claims and expiring leases (migrations V8 and V9). The pipeline is at-least-once: consumers must deduplicate by event ID. See `documentation/phase-59-payment-projection-outbox.md`.

## Phase 60 — Payment reliability, DLQ recovery and trace propagation
Added verifiable dead-letter envelopes with source Kafka coordinates and SHA-256 payload integrity, role-gated manual replay request construction, new replay command identities linked to original command IDs, and correlation/causation/W3C traceparent header helpers. Replay remains subject to the payment worker's durable business idempotency and state validation. This phase does not claim a live DLQ consumer, replay REST API, durable replay-request persistence or full OpenTelemetry instrumentation. See `documentation/phase-60-payment-reliability-dlq-tracing.md`.

## Phase 61 — Real-time fraud risk signals
Extended the FastAPI fraud-intelligence feature store with beneficiary familiarity, transaction channel and IP-country context. New explainable indicators include new beneficiaries, IP-country changes and declared-country/IP-country mismatches. Idempotency now includes the added request attributes. This remains a deterministic decision-support rules baseline using a local SQLite demo store, not a trained ML model or production fraud verdict. See `documentation/phase-61-real-time-fraud-risk-signals.md`.

## Phase 62 — Experimental machine-learning fraud scoring
Added a reproducible Scikit-learn pipeline (`StandardScaler` + class-weighted `LogisticRegression`), shared feature extraction, stratified evaluation metrics, model artifact/metadata generation, an experimental `/v1/fraud/ml-score` endpoint, and deterministic synthetic training data. The model card explicitly limits interpretation: demo metrics describe synthetic data only and are not real-world fraud performance. See `applications/backend/python/fraud-ml-service/README_ML.md` and `ML_MODEL_CARD.md`.

## Phase 63 — Advanced fraud ML evaluation
Added offline Logistic Regression / Random Forest / Gradient Boosting comparison, a local model registry manifest, transparent model-specific feature contribution proxies (not SHAP), and population stability index drift calculations. Model selection is evaluation-only and does not automatically deploy a candidate. Synthetic-data results are demonstration-only. See `applications/backend/python/fraud-ml-service/README_ADVANCED_ML.md`.

## Phase 64 — Fraud model governance and monitoring
Added a persistent SQLite model registry, candidate/challenger/champion lifecycle, champion replacement, rollback, governance audit events, prediction logging, delayed ground-truth labels and retrospective precision/recall/F1 monitoring. Governance endpoints fail closed unless `FRAUD_GOVERNANCE_API_KEY` is configured and supplied through `X-Governance-Key`. This is a single-node governance foundation: no live traffic splitting, automatic model promotion, Keycloak user-level RBAC or production-grade HA registry is claimed. See `applications/backend/python/fraud-ml-service/README_GOVERNANCE.md`.

## Phase 65 — Fraud MLOps observability
The Python fraud service now exposes Prometheus HTTP request, latency and scoring metrics at `/metrics`, plus a governance-key-protected PSI diagnostic endpoint at `/v1/fraud/monitoring/drift`. Added Grafana dashboard `observability/grafana/dashboards/fraud-ml-monitoring.json`, Prometheus alerts `observability/prometheus/rules/fraud-ml-alerts.yml`, and scrape configuration `observability/prometheus/fraud-ml-scrape.yml`. Drift bands are screening signals only; they do not trigger model promotion or payment declines. See `applications/backend/python/fraud-ml-service/README_MONITORING.md`.

## Phase 66 — Governed fraud model serving
Added champion-only governed inference at `POST /v1/fraud/serving/score`, a serving health endpoint, optional challenger shadow scoring, bounded artifact caching, artifact-root path confinement, durable prediction logging through the existing governance store, and Prometheus request/latency/cache metrics. Challenger output never affects the champion result. This is decision-support only and does not authorize or decline payments. Registry and cache remain SQLite/process-local reference implementations; joblib artifacts must come from a trusted pipeline. See `applications/backend/python/fraud-ml-service/README_SERVING.md`.

## Phase 67 — Real-Time Fraud Feature Store
Added idempotent fraud feature-event ingestion and customer-level rolling snapshots (5-minute/hourly velocity, 24-hour amount, known devices/beneficiaries, last country and freshness). Local SQLite WAL is used as a reference adapter; Redis/Kafka distributed integration and server-side inference enrichment remain follow-up work. See `documentation/phase-67-real-time-fraud-feature-store.md`.

## Phase 68 — Redis and Kafka feature integration
Added an optional Redis-backed online fraud feature store with Lua-atomic event deduplication/timeline writes, plus a Kafka feature worker that commits offsets only after successful Redis ingestion. Docker Compose selects Redis for the fraud API by default and runs a dedicated `fraud-feature-worker`. SQLite remains available for local fallback. See `documentation/phase-68-redis-kafka-feature-integration.md`. Processing is at-least-once with a 48-hour deduplication TTL; live broker/cache integration and deployment have not been validated in this phase.

## Phase 69 — End-to-end banking integration
Added a framework-independent transfer orchestration coordinator in the Java payment service. It coordinates account validation, fraud assessment, compliance screening, ledger reservation/posting, payment execution, settlement event publication and customer notification through explicit ports. It includes idempotency fingerprint handling, pre-reservation risk stops and compensation-required outcomes. Added a shared banking payment workflow event JSON Schema. This phase establishes the integration contract and orchestration logic; live adapters, durable workflow/idempotency persistence and end-to-end deployment are still required. See `documentation/phase-69-end-to-end-banking-integration.md`.

## Phase 70 — Enterprise Security Hardening
Transaction-service JWT validation now checks issuer, token time/signature and a configurable API audience; API sessions are stateless, security headers are configured, CORS remains explicit, and manual payment replay requires `ADMINISTRATOR` or `OPERATIONS_ANALYST`. The local Keycloak realm includes the operations analyst role. Added production hardening and security baseline documentation under `platform/security` and `platform/identity/keycloak`. Configure the Keycloak audience mapper before using the API; this phase does not claim full-platform penetration testing or complete resource-ownership audit. See `documentation/phase-70-enterprise-security.md`.

## Phase 71 — Enterprise Reliability & Performance Engineering
Added proposed SLO/error-budget definitions, downstream timeout/retry/circuit-breaker/bulkhead policy, an eight-scenario failure-mode matrix, a k6 steady-state soak test, and dependency-free policy validation. These are engineering baselines and test assets, not measured SLOs or proof of live fault tolerance. See `documentation/reliability/phase-71-reliability-performance.md`.

## Phase 72 — Frontend completion
The React customer portal now provides dashboard refresh, account/transfer/activity navigation, transaction search and direction filtering, and CSV export for the currently loaded activity page. The Angular operator console route/workflow surface is documented, including role-guarded compliance access and payment operations. Frontend dependency installation, production builds and live browser/API end-to-end tests remain outstanding in this environment. See `documentation/phase-72-frontend-completion.md`.

## Phase 73 — Deployment & CI/CD

Phase 73 corrects the root Compose service placement for treasury, adds a production-oriented Compose override and secret placeholder template, introduces a deployment preflight script, and adds GitHub Actions validation for Compose, YAML/JSON, Kustomize, Helm and Docker image build smoke checks for all existing Dockerfile contexts. See `documentation/phase-73-deployment-cicd.md`. This phase validates deployment configuration; it does not claim a live cloud deployment or production certification.


## Phase 74 — OneStopBank Enterprise 1.0 final portfolio release
Established the planned project finish line with a consolidated architecture overview, four interview-ready demonstration scenarios, a pre-demo checklist, explicit release boundaries and a repeatable `scripts/release-verify.sh` validation entry point. In this workspace the static validator passed (6 Maven POMs, 22 JSON files, 53 YAML files), API contract checks passed, fraud ML pytest passed (39), Kafka event bridge Node tests passed (28), customer JavaScript tests passed (9), and Go reconciliation tests passed. Full Java Maven/JUnit, React/Angular builds, live PostgreSQL/Kafka/Redis integration, Docker/Helm/Kubernetes/Terraform deployment, browser E2E, load/chaos tests, external payment rails and regulatory/security certification remain unverified. Go fraud-stream-consumer and notification-engine tests were blocked by missing go.sum entries; risk-engine required an unavailable Go 1.24 toolchain download. This is a portfolio/reference release, not a production-certified banking system. See `documentation/release/phase-74-final-release.md` and `documentation/release/architecture-and-demo-checklist.md`.

## Windows local demo quick start

For the Keycloak admin credentials, see `KEYCLOAK_ADMIN` and `KEYCLOAK_ADMIN_PASSWORD` in the root `.env` file. When `.env` is copied unchanged from `.env.example`, the local defaults are username `admin` and password `replace_with_local_secret`. The bootstrap administrator is persisted in the PostgreSQL volume; editing `.env` later does not automatically reset an existing password.

Start identity infrastructure from PowerShell at the repository root:

```powershell
if (!(Test-Path .env)) { Copy-Item .env.example .env }
docker compose config -q
docker compose up -d postgres keycloak
```

Start the React portal in a second PowerShell window:

```powershell
Set-Location applications/frontend/react-customer
npm install
npm run dev -- --host 127.0.0.1 --port 5173
```

Open `http://localhost:5173/`. The public welcome page renders even if Keycloak is offline; interactive sign-in requires Keycloak at `http://localhost:8180` and a user created in the `onestopbank` realm. See `documentation/local-development/windows-first-run.md` for troubleshooting and backend profile boundaries.

## Run the React customer portal with Docker Desktop

The React customer portal can be started as a Compose development service. From the repository root run:

```powershell
docker compose config -q
docker compose --profile frontend --profile integration up -d --build customer-portal banking-bff
```

Open `http://localhost:5173/`. See `documentation/local-development/react-customer-docker-start.md` for Windows troubleshooting and service logs. The public welcome page does not require the banking APIs; authenticated account and payment actions require their backend services.

## Run the React customer portal with Docker Desktop

The React customer portal can be started as a Compose development service. From the repository root in PowerShell run:

```powershell
.\scripts\start-customer-portal.ps1
```

The script validates Compose, builds the portal and Banking BFF, waits for `http://localhost:5173/`, and opens the browser. The equivalent manual command is:

```powershell
docker compose --profile frontend --profile integration up -d --build customer-portal banking-bff
```

See `documentation/local-development/react-customer-docker-start.md` for Windows troubleshooting and service logs. The public welcome page does not require the banking APIs; authenticated account and payment actions require their backend services.
