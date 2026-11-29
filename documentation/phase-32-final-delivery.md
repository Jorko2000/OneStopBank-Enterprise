# Phase 32 — Final Integration, Verification and Portfolio Handover

## Project status

OneStopBank Enterprise is a multi-service digital banking portfolio reference implementation. It demonstrates banking ledger concepts, payment lifecycles, identity and role-based access, event-driven processing, fraud and AML decision support, analyst workflows, observability and cloud-native deployment foundations.

This is a portfolio/demo system, not a licensed bank, payment processor or production-ready financial service.

## Architecture at a glance

```mermaid
flowchart LR
  Customer[React Customer Portal] --> Identity[Keycloak OIDC]
  Ops[Angular Operations Console] --> Identity
  Customer --> Tx[Transaction Service]
  Tx --> Risk[Go Risk Engine]
  Tx --> Behavioral[Python Fraud Intelligence]
  Tx --> Ledger[Java Ledger Service]
  Ledger --> DB[(PostgreSQL)]
  Ledger --> Outbox[Transactional Outbox]
  Outbox --> Kafka[(Kafka)]
  Kafka --> Stream[Go Fraud Stream Consumer]
  Stream --> Graph[Transaction Graph and Analytics]
  Ops --> Compliance[Java Compliance Service]
  Compliance --> DB
  Kafka --> Compliance
  Payments[Java Payment Service] --> Ledger
  Stream --> Ops
```

## Main service map

| Component | Technology | Local port | Responsibility |
|---|---|---:|---|
| Account Service | Java / Spring Boot | 8082 | Account domain foundation |
| Ledger Service | Java / Spring Boot | 8083 | Double-entry ledger and account operations |
| Transaction Service | Java / Spring Boot | 8084 | Transfer orchestration and risk gates |
| Risk Engine | Go | 8081 | Deterministic transaction risk policy |
| Notification Engine | Go | configured consumer | Durable inbox and notification event handling |
| Reconciliation Engine | Go | 8085 | Ledger/external-record comparison foundation |
| Payment Service | Java / Spring Boot | 8086 | Card authorization, capture, reversal, refund and settlement preparation |
| Compliance Service | Java / Spring Boot | 8087 | KYC, AML alerts, investigation cases and SAR drafts |
| Fraud Intelligence | Python / FastAPI | 8001 | Behavioral fraud signals and customer activity |
| Fraud Stream Consumer | Go | 8090 | Risk analytics and transaction graph APIs |
| Customer Portal | React / TypeScript | 5173 | Customer-facing banking experience |
| Operations Console | Angular | 4200 | Risk, compliance and operations workflows |
| Keycloak | OIDC | 8180 | Authentication and realm roles |
| Kafka UI | Web | 8080 | Local event inspection |
| Prometheus | Metrics | 9090 | Metrics collection |
| Grafana | Dashboards | 3001 | Operational dashboards |

Ports are local defaults and may vary with environment configuration.

## Start locally

Prerequisites:
- Docker Engine and Docker Compose v2.
- Git.
- Python 3.11+ and PyYAML for repository static validation.
- Go toolchain for Go package tests.
- Java 21 and Maven 3.9+ for Java builds.
- Node.js/npm for frontend builds.

```bash
git clone <your-repository-url>
cd OneStopBank-Enterprise
cp .env.example .env
# Replace every placeholder in .env with local-only secrets.
docker compose config
docker compose up -d --build
docker compose ps
```

The Compose stack is a local development foundation. Some frontend applications and backend services may be run from their own directories according to their README/application configuration; the Compose file does not claim to deploy every frontend or every backend component.

Run static repository checks:

```bash
python -m pip install pyyaml
python scripts/validate-project.py
```

Run local service smoke checks after the relevant services are started:

```bash
bash scripts/smoke-test.sh
```

The smoke script checks HTTP health endpoints only. It does not validate authentication, money movement, Kafka delivery, database migrations or business correctness.

## Suggested portfolio demonstration

1. Authenticate through Keycloak as a customer and show the customer portal.
2. Create or use two test accounts and demonstrate a transfer with an idempotency key.
3. Show the ledger journal and transaction history; explain why every posted transfer must balance.
4. Trigger a risk review using configured risk signals and show the analyst decision workflow.
5. Demonstrate payment authorization, capture and refund state transitions using test data only.
6. Open the fraud intelligence dashboard and explain the difference between behavioral signals and graph heuristics.
7. Show a transaction graph finding and explicitly create an investigation case.
8. Open the compliance case, show its initial evidence note, assign it, add an investigation note and progress its status.
9. Show Prometheus/Grafana monitoring and explain the operational gaps that remain.

Use synthetic identities, synthetic account identifiers and non-real funds only.

## Verification record

The repository includes focused tests and static checks accumulated during the phased build. At final packaging:
- Go graph analytics package tests were run successfully in Phase 31.
- Earlier Python behavioral fraud tests passed six cases in Phase 30.
- Maven POM XML, JSON configuration and Docker Compose YAML parsing were checked in Phase 31.
- The final repository validator is provided to repeat metadata/configuration checks locally.
- No claim is made that every service builds, all frontends compile, all containers start together, or end-to-end flows pass. Those require a full local toolchain and runtime environment.

## Known limitations and production blockers

- Analytics endpoints still need JWT validation or a trusted authenticated gateway.
- Local Kafka uses PLAINTEXT; production needs authenticated encrypted transport and ACLs.
- Local Compose credentials and shared database credentials are for demonstration only.
- Graph and risk analytics JSONL journals are single-node demo persistence.
- Some event consumers and orchestration flows need more complete replay, retention, backpressure and recovery policies.
- Payment integration is not connected to an external card network/acquirer; settlement prepares data but does not execute payouts.
- Sanctions/PEP screening provider integration and regulator filing are not implemented.
- Load, penetration, disaster recovery, chaos and full end-to-end tests have not been completed.
- Real financial deployment requires regulatory, legal, security, operational and independent engineering review.

## Interview narrative

Present this as a system you designed and implemented incrementally to demonstrate architecture and engineering judgment. Be transparent about which components are runnable, which are foundations, which tests you personally executed, and which production controls remain. The strongest discussion points are ledger invariants, idempotency, transactional outbox/inbox, OAuth2/OIDC role boundaries, event replay, risk explainability, auditability and explicit failure modes.
