# OneStopBank Enterprise

### Enterprise Digital Banking Platform — Polyglot Microservices, Event-Driven Architecture, Fraud Intelligence & Operations

[![Java](https://img.shields.io/badge/Java-21-orange)](https://www.java.com/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4-brightgreen)](https://spring.io/projects/spring-boot)
[![Go](https://img.shields.io/badge/Go-1.23%2B-00ADD8)](https://go.dev/)
[![Python](https://img.shields.io/badge/Python-3.12%2B-3776AB)](https://www.python.org/)
[![React](https://img.shields.io/badge/React-19-61DAFB)](https://react.dev/)
[![Angular](https://img.shields.io/badge/Angular-19-DD0031)](https://angular.dev/)
[![Kafka](https://img.shields.io/badge/Apache%20Kafka-3.8-231F20)](https://kafka.apache.org/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED)](https://www.docker.com/)

**OneStopBank Enterprise** is a portfolio-grade digital banking platform designed to demonstrate how a modern financial-services product can be decomposed into independently focused services, connected through secure APIs and asynchronous events, and operated with observability, reliability and governance in mind.

It brings together customer-facing banking experiences, employee operations workflows, account and ledger domains, payment orchestration foundations, fraud and risk decision support, AML/KYC case workflows, treasury concepts, event processing, and cloud-native deployment assets in one multi-language monorepository.

> **Project status and scope:** This is an educational portfolio/reference platform. It is not a licensed bank, payment institution, card processor, custody service or production-ready financial system. Some capabilities are implemented as executable local services; others are workflow foundations, adapters, schemas, API contracts, reference implementations or infrastructure templates. External payment rails, real card networks, regulated KYC/AML providers and production cloud services are not represented as live integrations. See [Implementation boundaries](#implementation-boundaries-and-honest-scope) before relying on any capability claim.

---

## Table of contents

- [1. Product vision and purpose](#1-product-vision-and-purpose)
- [2. Who the platform is designed for](#2-who-the-platform-is-designed-for)
- [3. Platform capabilities](#3-platform-capabilities)
- [4. Architecture](#4-architecture)
- [5. Technology stack](#5-technology-stack)
- [6. Applications and local addresses](#6-applications-and-local-addresses)
- [7. Repository structure](#7-repository-structure)
- [8. Local setup](#8-local-setup)
- [9. Start each application](#9-start-each-application)
- [10. Identity, roles and demo users](#10-identity-roles-and-demo-users)
- [11. Main business and technical workflows](#11-main-business-and-technical-workflows)
- [12. API and integration entry points](#12-api-and-integration-entry-points)
- [13. Screenshots and product tour](#13-screenshots-and-product-tour)
- [14. Testing and quality checks](#14-testing-and-quality-checks)
- [15. Observability and operations](#15-observability-and-operations)
- [16. Security principles](#16-security-principles)
- [17. Deployment and infrastructure foundations](#17-deployment-and-infrastructure-foundations)
- [18. Implementation boundaries and honest scope](#18-implementation-boundaries-and-honest-scope)
- [19. Suggested demonstration scenarios](#19-suggested-demonstration-scenarios)
- [20. Roadmap and further engineering](#20-roadmap-and-further-engineering)
- [21. Documentation index](#21-documentation-index)

---

## 1. Product vision and purpose

The purpose of OneStopBank Enterprise is to provide a coherent engineering model of a digital banking ecosystem rather than a single CRUD application. It explores the technical boundaries that appear in banking and financial platforms: identity, customer and account ownership, money movement, ledger integrity, fraud controls, compliance review, asynchronous event delivery, operational visibility and controlled recovery.

The platform is intended to demonstrate:

1. **Domain-oriented service design** — separate business capabilities into services with explicit responsibilities and API boundaries.
2. **Polyglot engineering** — select Java, Go, Python and TypeScript/JavaScript for different workloads instead of forcing every component into one language.
3. **Financial correctness** — model transfers around ledger entries, integer minor currency units, idempotency, state transitions and auditability.
4. **Synchronous and asynchronous integration** — use HTTP APIs for request/response operations and Kafka events for decoupled processing.
5. **Security-conscious application design** — centralize identity in Keycloak, use OIDC/JWT foundations, and model role-specific customer and employee experiences.
6. **Decision support and investigation** — provide explainable risk signals, fraud analytics, model governance foundations and compliance case workflows.
7. **Operational engineering** — include metrics, dashboards, traces, health endpoints, retry/DLQ concepts, CI workflows, containerization and deployment templates.

### Product concept

OneStopBank is designed as a **single digital banking environment with multiple role-specific interfaces**:

- A customer portal for account overview, activity and customer journeys.
- An operations console for staff workflows, risk/compliance review and payment operations.
- A backend domain layer for accounts, ledger, transactions, payments and treasury.
- Intelligence services for rules-based risk analysis, fraud features and experimental ML.
- A streaming and integration layer for banking events, projections, notifications and reconciliation foundations.
- An operational platform for identity, data, monitoring, local development and deployment.

The intended result is a portfolio system that can be used to discuss architecture, backend engineering, distributed systems, frontend integration, event-driven processing, platform engineering, security and software quality in one repository.

## 2. Who the platform is designed for

| Persona | Example responsibilities | Relevant platform areas |
|---|---|---|
| Customer | Review account information, inspect transaction activity and access customer journeys | React customer portal, JavaScript customer experience, identity realm |
| Bank operator | Review operational queues and manage permitted payment or account workflows | Angular operations console, Banking BFF, transaction/payment services |
| Risk analyst | Review risk decisions, signals and investigation material | Go risk engine, Python fraud service, analytics service, Grafana |
| Compliance officer | Review KYC/AML alerts, maintain case notes and work through compliance states | Java compliance service, Angular compliance workspace, Kafka events |
| Operations analyst | Inspect payment execution state, exceptions and recovery workflows | Payment operations APIs, outbox/projection foundations, audit records |
| Administrator | Manage platform users, clients and realm-level permissions | Keycloak administration, infrastructure and platform configuration |

Role names are declared in the local Keycloak realm configuration. The repository does not provision ready-to-use customer or operator accounts by default; local demo users must be created explicitly.

## 3. Platform capabilities

The following describes the capabilities and engineering concepts represented in the repository. It does not imply that every flow is connected end-to-end in a running local deployment.

### 3.1 Customer banking experience

- Customer-facing portal foundation built with React and TypeScript.
- Separate vanilla JavaScript ES2022 customer experience for demonstrating native browser APIs and modular frontend architecture.
- Customer authentication foundation using Keycloak OIDC Authorization Code Flow with PKCE (S256).
- Account overview, sample balances, transaction/activity presentation and customer-oriented navigation in the UI layer.
- Form validation and API-client foundations for transfer journeys.
- Shared Banking BFF contract for customer session information and transfer validation.

**Important:** UI sample balances and sample activity are illustrative data. The JavaScript BFF transfer-validation endpoint validates request shape and guardrails; it does not submit a payment or move funds. The React customer portal README also describes the authenticated view as a presentation shell rather than a live banking client.

### 3.2 Employee and administration experience

- Angular 19 standalone application for bank staff and administrators.
- Angular Material and CDK building blocks for an enterprise operations interface.
- Keycloak authentication integration and route guards.
- Realm-role boundaries for operator and administrator access.
- Dashboard, payment operations, compliance and risk-oriented workflow surfaces.
- Employee-facing presentation and operational data views.

The Angular UI includes illustrative dashboard content. Backend authorization must still be enforced on every protected API; hiding a route in the browser is not a substitute for server-side authorization.

### 3.3 Accounts and customer domain

- Java/Spring Boot account service foundation.
- Account domain API and persistence boundaries.
- PostgreSQL as the primary relational persistence target.
- Account and ownership concepts used by transaction and gateway workflows.

### 3.4 Ledger and financial correctness

- Java/Spring Boot ledger service.
- Journal and ledger-entry domain concepts.
- Double-entry accounting invariants and balanced debit/credit representation.
- Transactional database boundaries for posted ledger operations.
- Transactional outbox foundations for publishing events after durable state changes.
- Database migrations managed through Flyway in relevant Java services.

**Financial modeling rule:** monetary values should be represented as integer minor units (for example, cents) or a rigorously defined decimal type. Binary floating-point should not be used for monetary arithmetic.

### 3.5 Transaction orchestration

- Java/Spring Boot transaction service.
- Transfer lifecycle and status concepts.
- Idempotency-key handling and request fingerprint concepts.
- Coordination boundaries for account validation, risk assessment, compliance screening, ledger reservation/posting, payment execution and event publication.
- Optimistic-locking and recovery concepts documented in the phase material.

The end-to-end coordinator is an integration foundation. A complete production-grade workflow still requires durable orchestration state, fully connected adapters, failure injection, reconciliation and end-to-end verification in the deployment environment.

### 3.6 Payments, cards and merchant settlement foundations

- Java/Spring Boot payment service.
- Authorization, capture, reversal, refund and settlement lifecycle concepts.
- Merchant settlement preparation and fee-calculation foundations.
- Payment operations and exception-handling concepts.
- Payment event projections, outbox publishing and dead-letter/replay patterns.
- Card and merchant acquiring domain schemas and contracts.

**Boundary:** this project is not connected to Visa, Mastercard, a live acquirer, issuer processor, banking switch or real payout rail. Payment and card capabilities are reference-domain workflows, not a live payment processing service.

### 3.7 Fraud and risk decision support

- Go risk engine for deterministic synchronous risk evaluation.
- Python FastAPI fraud intelligence service for rule-based and feature-driven analysis.
- Customer activity/velocity feature concepts and online feature-store interfaces.
- Kafka-to-Redis feature ingestion worker foundation.
- Graph and transaction-network analytics endpoints in the Go fraud stream consumer.
- Risk reason codes and explainable decision outputs.
- Experimental Scikit-learn training/evaluation and model-serving components.
- Model registry, champion/challenger governance concepts, prediction logging and drift/PSI monitoring foundations.

**Boundary:** model artefacts and example data are demonstration assets. Model output is decision support and must not independently authorize or decline real customer payments. Experimental scores do not establish production fraud accuracy.

### 3.8 AML/KYC and compliance workflows

- Java/Spring Boot compliance service.
- KYC review and AML alert concepts.
- Rule-based high-value and suspicious-activity indicators.
- Compliance case records, analyst workflow and audit-note foundations.
- Kafka consumption of selected transaction events and dead-letter/recovery patterns.
- Suspicious Activity Report (SAR) draft workflow concepts.

**Boundary:** there is no live sanctions/PEP data provider, regulated identity-verification vendor or regulator filing connection. These are engineering workflow foundations, not a substitute for a regulated compliance program.

### 3.9 Treasury, FX, savings and reconciliation concepts

- Java treasury service for currency metadata, indicative FX quote/conversion concepts, savings interest accrual and merchant settlement calculations.
- Go reconciliation engine for comparing internal ledger rows with external settlement/provider records using stable references, minor-unit amounts and currencies.
- Reconciliation API foundation and exception comparison concepts.
- Liquidity and funding metric documentation.

No live FX market feed, bank statement ingestion, external settlement provider or payout integration is implied.

### 3.10 Open Banking and API gateway foundations

- Node.js/TypeScript Banking Backend-for-Frontend (BFF).
- JWT validation through Keycloak issuer/JWKS configuration.
- Allowlisted upstream routing for named backend service domains.
- Session endpoint and role-protected operations demonstration endpoint.
- Open Banking consent and provider-contract foundations.
- Transfer request validation with Zod.
- Security headers, CORS allowlist, structured logging and request metrics.
- Redis Streams/Pub/Sub event distribution and server-sent events (SSE) recovery foundations.

Open Banking APIs and provider adapters are reference integration surfaces. No live bank data aggregator or external account provider is connected by default.

### 3.11 Event-driven integration

- Apache Kafka as the event broker in the local platform configuration.
- Versioned banking event envelope and topic naming conventions.
- Transactional outbox/inbox design material.
- Node.js Kafka event bridge using KafkaJS.
- Go Kafka consumers and notification/reconciliation processing foundations.
- Python fraud feature worker.
- Dead-letter topic, bounded retry, replay and consumer idempotency concepts.
- Redis Streams and Pub/Sub for distributed event fan-out and replay windows.

Kafka processing is treated as **at-least-once**. Consumers must be idempotent and use durable deduplication where a repeated event could cause a duplicate business action. Exactly-once external money movement is not claimed.

## 4. Architecture

### 4.1 High-level system view

```mermaid
flowchart TB
    subgraph Channels[User-facing channels]
      React[React + TypeScript Customer Portal]
      JS[Vanilla JavaScript Customer App]
      Angular[Angular Operations Console]
    end

    Identity[Keycloak / OIDC]
    BFF[Node.js + TypeScript Banking BFF]

    subgraph Domains[Banking domain services]
      Account[Java Account Service]
      Transaction[Java Transaction Service]
      Ledger[Java Ledger Service]
      Payment[Java Payment Service]
      Compliance[Java Compliance Service]
      Treasury[Java Treasury Service]
    end

    subgraph Intelligence[Risk and intelligence]
      Risk[Go Risk Engine]
      Fraud[Python FastAPI Fraud Intelligence]
      Analytics[Go Fraud Stream / Graph Analytics]
    end

    subgraph Events[Event and integration layer]
      Kafka[(Apache Kafka)]
      Bridge[Node.js Kafka Event Bridge]
      Notification[Go Notification Engine]
      Reconciliation[Go Reconciliation Engine]
      Redis[(Redis / Feature Store / Streams)]
    end

    subgraph Data[Persistence]
      PostgreSQL[(PostgreSQL)]
      FraudStore[(Fraud local store / model registry)]
    end

    subgraph Operations[Platform operations]
      Prometheus[Prometheus]
      Grafana[Grafana]
      OTel[OpenTelemetry Collector]
    end

    React --> Identity
    JS --> Identity
    Angular --> Identity
    React --> BFF
    JS --> BFF
    Angular --> BFF
    BFF --> Account
    BFF --> Transaction
    BFF --> Compliance
    BFF --> Analytics
    Transaction --> Risk
    Transaction --> Fraud
    Transaction --> Ledger
    Transaction --> Payment
    Payment --> Ledger
    Account --> PostgreSQL
    Ledger --> PostgreSQL
    Transaction --> PostgreSQL
    Payment --> PostgreSQL
    Compliance --> PostgreSQL
    Treasury --> PostgreSQL
    Ledger --> Kafka
    Transaction --> Kafka
    Payment --> Kafka
    Kafka --> Bridge
    Kafka --> Notification
    Kafka --> Compliance
    Kafka --> Analytics
    Kafka --> Fraud
    Fraud --> Redis
    Fraud --> FraudStore
    Reconciliation --> PostgreSQL
    BFF --> Redis
    Prometheus -. scrape .-> BFF
    Prometheus -. scrape .-> Fraud
    OTel -. telemetry .-> Domains
    Grafana --> Prometheus
```

This diagram communicates the intended boundaries and principal integration paths. It is not a claim that every connection has been exercised end-to-end in the same live Compose session.

### 4.2 Architectural patterns represented

| Pattern | Why it is used | Where it appears |
|---|---|---|
| Domain-oriented services | Keep business capabilities focused and independently changeable | Account, ledger, transaction, payment, compliance, treasury |
| Backend for Frontend | Give browser applications a controlled API entry point | Node.js Banking BFF |
| OIDC / JWT | Centralize identity and token-based API authentication | Keycloak, BFF and Spring resource-server configuration |
| Double-entry ledger | Preserve balanced accounting movements | Ledger service and ledger documentation |
| Idempotency | Make retried commands safe to process | Transfer/payment workflows and event consumers |
| Transactional outbox | Publish events only after the business transaction is durable | Ledger, transaction/payment event foundations |
| Durable inbox / deduplication | Prevent repeat event processing from repeating business effects | Compliance and event consumers |
| Saga / compensation concepts | Coordinate multi-service payment workflows and failures | Payment orchestration documentation and coordinator |
| Dead-letter queues | Isolate records that cannot be processed normally | Kafka bridge and event pipeline foundations |
| Observability | Make service health, request behaviour and platform signals visible | Actuator, Prometheus, Grafana, OpenTelemetry |
| Infrastructure as Code | Describe repeatable cloud platform resources | Terraform AWS/Azure foundations |

### 4.3 Synchronous and asynchronous communication

- **HTTP/REST** is used for customer/API requests, service-to-service validation, operations endpoints and health checks.
- **Kafka** is used for business event distribution, fraud feature ingestion, compliance event consumption, notification intent and projection foundations.
- **Redis** is used for cache/online feature and distributed event-delivery foundations.
- **SSE** is used for authenticated server-to-browser event streaming in the BFF foundation.
- **gRPC/Protobuf, RabbitMQ, NATS JetStream and Flink** are represented by contracts, configuration or optional platform foundations; they should not be described as mandatory live dependencies of the default local stack.

## 5. Technology stack

The versions below reflect repository manifests and local configuration at the time this README was prepared. Patch versions may change as dependencies are updated.

### 5.1 Backend engineering

| Technology | Version / baseline | Responsibility |
|---|---|---|
| Java | 21 | Banking domain services and transactional business logic |
| Spring Boot | 3.4.2 | REST APIs, dependency injection, configuration and service runtime |
| Spring Web | Spring Boot managed | HTTP controllers and APIs |
| Spring Data JPA / Hibernate | Spring Boot managed | Relational persistence and entity mapping |
| Spring Security OAuth2 Resource Server | Spring Boot managed | JWT-based API security foundation |
| Spring Kafka | Spring Boot managed | Kafka producers and consumers |
| Flyway | Spring Boot managed | Versioned database migrations |
| Micrometer / Actuator | Spring Boot managed | Health, metrics and observability endpoints |
| Go | Go 1.23+ / module-specific toolchain | Risk engine, stream consumer, notification and reconciliation services |
| kafka-go | 0.4.x | Kafka consumer/producer integration in Go services |
| pgx | 5.7.x | PostgreSQL driver used by Go components where applicable |
| Python | 3.12+ target | Fraud intelligence, ML evaluation and feature processing |
| FastAPI | 0.115.x | Python HTTP API framework |
| Pydantic | 2.10.x | Request and response validation |
| scikit-learn | 1.8.x | Experimental fraud model training/evaluation |
| NumPy / Joblib | Manifest ranges | Numerical processing and model artefact persistence |
| Redis client / confluent-kafka | Manifest versions | Online feature and Kafka integration |
| Node.js | Node 20+/22+ depending on app manifest | BFF, Kafka bridge and frontend tooling |
| TypeScript | 5.7.x | Typed BFF, React and Angular code |
| Express | 4.21.x | Banking BFF HTTP application |
| jose | 5.9.x | JWT/JWKS validation utilities |
| Zod | 3.24.x | Runtime request schema validation |
| Pino / pino-http | 9.x / 10.x | Structured request logging |
| KafkaJS | 2.2.x | Node.js Kafka event bridge |

### 5.2 Frontend engineering

| Technology | Version / baseline | Responsibility |
|---|---|---|
| React | 19 | Customer-facing frontend |
| TypeScript | 5.7.x | Frontend type safety |
| Vite | 6.1.x | Frontend development server and build tooling |
| Redux Toolkit | 2.5.x | Client state management foundation |
| TanStack Query | 5.66.x | Server-state and API query management |
| Material UI | 6.4.x | React UI components |
| React Hook Form | 7.54.x | Form state and validation integration |
| Zod | 3.24.x | Runtime data validation |
| Recharts | 2.15.x | Charts and financial insight visualization |
| Axios | 1.7.x | HTTP client |
| Angular | 19.1.x | Employee and admin console |
| Angular Material / CDK | 19.x | Enterprise UI components and accessibility primitives |
| NgRx | 19.x | Angular state management foundation |
| RxJS | 7.8.x | Reactive programming and async streams |
| Keycloak JS | 26.x | Browser OIDC integration |
| Vanilla JavaScript | ES2022 | Separate customer experience using native browser APIs and ES modules |
| Playwright / Cypress / Vitest | Manifest versions | Browser and component testing foundations |

### 5.3 Data, messaging and platform

| Technology | Version / baseline | Purpose |
|---|---|---|
| PostgreSQL | 16 | Primary relational database and local persistence |
| Redis | 7 | Cache, feature store and distributed event-delivery foundations |
| Apache Kafka | 3.8.1 in the updated local configuration | Event streaming and inter-service event distribution |
| Keycloak | 26.1 | Identity provider, OIDC realm, clients and roles |
| Docker / Docker Compose | Compose v2 | Local container runtime and service orchestration |
| Prometheus | 2.55.1 | Metrics scraping and alert evaluation |
| Grafana | 11.3.0 | Operational dashboards and visual monitoring |
| OpenTelemetry Collector | 0.118.0 | Telemetry collection and export foundation |
| Redis Exporter | 1.67.0 | Redis metrics exporter |
| Kafka Exporter | 1.8.0 | Kafka metrics exporter |
| Kubernetes | Deployment target | Container orchestration foundation |
| Helm | Chart-based packaging | Reusable service deployment templates |
| Kustomize | Manifest overlays | Environment-specific Kubernetes configuration |
| Terraform | AWS/Azure provider foundations | Infrastructure as Code examples |
| Argo CD | GitOps manifests | Declarative delivery foundation |

### 5.4 Additional integration and data contracts

The repository also contains optional or reference foundations for Oracle, MongoDB, Cassandra, ClickHouse, Elasticsearch, RabbitMQ, NATS JetStream, Apache Flink and gRPC/Protobuf. Their presence as schemas, connectors, example definitions or infrastructure files does not mean they are all started by default or connected to every banking service.

## 6. Applications and local addresses

The following addresses are intended for a local development environment on the same computer. A service is reachable only after it has been started successfully. Some backend applications run separately from the default Docker Compose group, and optional Compose profiles may be required.

### 6.1 User-facing applications

| Application | Local address | How it is started |
|---|---|---|
| React customer portal | [http://localhost:5173/](http://localhost:5173/) | `customer-portal` Compose service or Vite from its application directory |
| Angular operations/admin console | [http://localhost:4200/](http://localhost:4200/) | `npm start` in `applications/frontend/angular-admin` |
| Vanilla JavaScript customer app | [http://localhost:5174/](http://localhost:5174/) | Vite with `--port 5174` to avoid conflict with the React portal |

### 6.2 Identity, messaging and operational interfaces

| Component | Local address | Notes |
|---|---|---|
| Keycloak | [http://localhost:8180/](http://localhost:8180/) | Identity provider and admin console |
| Keycloak OIDC discovery | [http://localhost:8180/realms/onestopbank/.well-known/openid-configuration](http://localhost:8180/realms/onestopbank/.well-known/openid-configuration) | Discovery document for the `onestopbank` realm |
| Kafka UI | [http://localhost:8080/](http://localhost:8080/) | Topic, consumer and broker inspection |
| Grafana | [http://localhost:3001/](http://localhost:3001/) | Dashboards and operational visualization |
| Prometheus | [http://localhost:9090/](http://localhost:9090/) | Query and scrape target inspection |
| OpenTelemetry OTLP gRPC | `localhost:4317` | Collector receiver |
| OpenTelemetry OTLP HTTP | `localhost:4318` | Collector receiver |
| OpenTelemetry Prometheus exporter | `localhost:9464` | Collector metrics endpoint |

### 6.3 Data services and exporters

| Component | Local address | Notes |
|---|---|---|
| PostgreSQL | `localhost:5432` | Local relational database |
| Redis | `localhost:6379` | Local cache/feature/event store |
| Kafka broker (host listener) | `localhost:9092` | For apps running directly on Windows/macOS/Linux |
| Redis Exporter | `localhost:9121` | Exporter metrics |
| Kafka Exporter | `localhost:9308` | Exporter metrics |

**Kafka listener convention in the updated local configuration:** applications running on the host use `localhost:9092`; containers on the Compose network use `kafka:9092`. Kafka UI also uses `kafka:9092`. Do not mix this with the earlier `kafka:29092` Bitnami listener configuration. If an old `29092` reference remains in a Compose environment variable, update it to match the broker configuration before starting the affected service.

### 6.4 Backend service addresses

These are service ports defined by the respective application configuration or runbooks. They are not all guaranteed to be published by the base Compose stack.

| Service | Technology | Local base URL | Useful check / entry point |
|---|---|---|---|
| Risk Engine | Go | `http://localhost:8081` | `GET /health`; `POST /v1/risk/evaluate` |
| Account Service | Java / Spring Boot | `http://localhost:8082` | `GET /actuator/health` |
| Ledger Service | Java / Spring Boot | `http://localhost:8083` | `GET /actuator/health` |
| Transaction Service | Java / Spring Boot | `http://localhost:8084` | `GET /actuator/health` |
| Reconciliation Engine | Go | `http://localhost:8085` | `POST /api/v1/reconciliation/compare` |
| Payment Service | Java / Spring Boot | `http://localhost:8086` | `GET /actuator/health` |
| Compliance Service | Java / Spring Boot | `http://localhost:8087` | `GET /actuator/health` |
| Treasury Service | Java / Spring Boot | `http://localhost:8089` | `GET /actuator/health` |
| Fraud Stream / Analytics | Go | `http://localhost:8090` | `GET /health`; `/v1/analytics/graph`; `/v1/analytics/risk` |
| Banking BFF | Node.js / TypeScript | `http://localhost:8091` | `/health/live`, `/health/ready`, `/metrics` |
| Fraud Intelligence API | Python / FastAPI | `http://localhost:8001` | `/health`; [Swagger UI] at `/docs`; `/metrics` |

For Spring services, Actuator exposure depends on that service's configuration and runtime dependencies. A URL is not proof that the service is currently running.

### 6.5 Useful API documentation URLs

- Fraud service Swagger UI: [http://localhost:8001/docs](http://localhost:8001/docs)
- Fraud service OpenAPI JSON: [http://localhost:8001/openapi.json](http://localhost:8001/openapi.json)
- Banking BFF health: [http://localhost:8091/health/live](http://localhost:8091/health/live)
- Banking BFF readiness: [http://localhost:8091/health/ready](http://localhost:8091/health/ready)
- Banking BFF metrics: [http://localhost:8091/metrics](http://localhost:8091/metrics)

## 7. Repository structure

```text
OneStopBank-Enterprise/
├── applications/
│   ├── backend/
│   │   ├── java/
│   │   │   ├── account-service/
│   │   │   ├── ledger-service/
│   │   │   ├── transaction-service/
│   │   │   ├── payment-service/
│   │   │   ├── compliance-service/
│   │   │   └── treasury-service/
│   │   ├── go/
│   │   │   ├── risk-engine/
│   │   │   ├── fraud-stream-consumer/
│   │   │   ├── notification-engine/
│   │   │   └── reconciliation-engine/
│   │   ├── python/
│   │   │   └── fraud-ml-service/
│   │   └── node/
│   │       ├── banking-bff/
│   │       └── kafka-event-bridge/
│   └── frontend/
│       ├── react-customer/
│       ├── angular-admin/
│       └── javascript-customer/
├── api-contracts/             # OpenAPI and versioned event contracts
├── data-platform/             # Database initialization, migrations, schemas and connectors
├── documentation/             # Architecture, phases, ADRs, runbooks and release notes
├── infrastructure/            # Terraform and cloud infrastructure foundations
├── observability/             # Dashboard and Prometheus assets
├── platform/
│   ├── identity/              # Keycloak realm and hardening guides
│   ├── messaging/              # Kafka-adjacent and optional messaging contracts
│   ├── monitoring/             # Alert rules
│   ├── observability/          # Prometheus and OTel configuration
│   ├── kubernetes/              # Kubernetes manifests and overlays
│   ├── helm/                   # Helm chart
│   ├── terraform/               # AWS and Azure Terraform foundations
│   ├── gitops/                  # Argo CD configuration
│   └── security/                # Vault, External Secrets and workload identity templates
├── scripts/                    # Validation, smoke checks, release and startup scripts
├── shared/                     # Shared event contracts and schemas
├── testing/                    # Contract, Cypress, Playwright, k6 and JMeter test assets
├── tests/                       # Performance and reliability tests
├── docker-compose.yml
├── docker-compose.production.yml
├── docker-compose.data-platform.yml
├── .env.example
└── README.md
```

## 8. Local setup

### 8.1 Prerequisites

For the complete local development experience, install:

- Windows 10/11, macOS or Linux.
- Docker Desktop with Docker Compose v2 (or Docker Engine + Compose plugin).
- Git.
- Node.js 22+ and npm for the frontends and Node services.
- Java 21 and Maven 3.9+ for the Java services.
- Go toolchain compatible with the module being built (some modules target Go 1.23/1.24).
- Python 3.12+ for the fraud intelligence service and repository scripts.
- Optional tooling for extended validation: Helm, kubectl, Terraform, Trivy, k6 and JMeter.

### 8.2 Clone the repository

```bash
git clone https://github.com/Jorko2000/OneStopBank-Enterprise.git
cd OneStopBank-Enterprise
```

If the repository is private, authenticate with GitHub before cloning.

### 8.3 Create the local environment file

**Windows PowerShell:**

```powershell
if (!(Test-Path .env)) {
    Copy-Item .env.example .env
}
notepad .env
```

**macOS/Linux:**

```bash
cp .env.example .env
$EDITOR .env
```

Change every placeholder password, token and secret to a local-only value before starting services. Never commit `.env`, database dumps, private keys or real customer information. Keep `.env.example` limited to safe placeholders.

### 8.4 Validate and start the local platform

From the repository root:

```powershell
docker compose config -q
docker compose up -d --build
docker compose ps
```

For a focused infrastructure startup, you can start the core dependencies first:

```powershell
docker compose up -d postgres redis kafka keycloak
```

Then start monitoring and messaging UI services:

```powershell
docker compose up -d kafka-ui prometheus grafana otel-collector redis-exporter kafka-exporter
```

Start the integration profile when the Kafka bridge is required:

```powershell
docker compose --profile integration up -d --build kafka-event-bridge
```

The treasury service is defined under the `banking-products` profile in the base project configuration:

```powershell
docker compose --profile banking-products up -d --build treasury-service
```

> The exact services included in the default `docker compose up` set depend on the checked-in Compose file and its profiles. `docker compose config --services` lists the services known to Compose. `docker compose ps -a` shows what is actually running, exited or waiting.

### 8.5 Verify local containers

```powershell
docker compose ps -a
docker compose logs --tail=80 kafka
docker compose logs --tail=80 keycloak
docker compose logs --tail=80 grafana
```

Do not use `docker compose down -v` as a routine troubleshooting command; `-v` removes named volumes and can delete local database, Kafka, Redis and Grafana data.

## 9. Start each application

### 9.1 React customer portal

Run in a separate terminal if you are not using the Compose `customer-portal` service:

```powershell
cd applications/frontend/react-customer
npm install
npm run dev -- --host 127.0.0.1 --port 5173
```

Open [http://localhost:5173/](http://localhost:5173/).

Build for local production-bundle verification:

```powershell
npm run typecheck
npm run build
```

Or, when using the Compose development service, run from the project root:

```powershell
docker compose up -d --build customer-portal banking-bff
```

The customer portal's public welcome page is not proof of a live banking backend. Authenticated account and payment functions require the corresponding identity and backend services to be running and correctly configured.

### 9.2 Angular operations console

Run in a separate PowerShell window:

```powershell
cd applications/frontend/angular-admin
npm install
npm start
```

Open [http://localhost:4200/](http://localhost:4200/).

Build check:

```powershell
npm run build
```

The Angular route guard expects the appropriate Keycloak realm role. The app README documents `BANK_OPERATOR` or `ADMINISTRATOR` for operator/admin access. A user must be created in Keycloak; the realm import does not create demo users.

### 9.3 Vanilla JavaScript customer app

Run this separately from the React Vite server. Use port 5174 to avoid competing for 5173:

```powershell
cd applications/frontend/javascript-customer
npm install
npm run dev -- --host 127.0.0.1 --port 5174
```

Open [http://localhost:5174/](http://localhost:5174/).

Run its built-in Node tests and production build:

```powershell
npm test
npm run build
```

This app uses native ES modules and browser APIs. Its transfer endpoint is validation-only and does not move funds.

### 9.4 Banking BFF

The BFF can be started as a Compose service:

```powershell
docker compose up -d --build banking-bff
```

Or directly:

```powershell
cd applications/backend/node/banking-bff
npm install
npm run dev
```

Health checks:

- `http://localhost:8091/health/live`
- `http://localhost:8091/health/ready`
- `http://localhost:8091/metrics`

For direct local execution, review `applications/backend/node/banking-bff/.env.example` and configure the Keycloak issuer, audience, Redis connection, allowed browser origins, upstream service URLs and event-ingestion secret.

### 9.5 Python fraud intelligence service

```powershell
cd applications/backend/python/fraud-ml-service
python -m venv .venv
.venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
uvicorn app.main:app --reload --host 127.0.0.1 --port 8001
```

Open [http://localhost:8001/docs](http://localhost:8001/docs).

Useful endpoints include:

- `GET /health`
- `POST /v1/fraud/score`
- `POST /v1/fraud/ml-score`
- `GET /v1/fraud/customers/{customer_id}/activity`
- `GET /metrics`
- Additional governance, monitoring, serving and feature endpoints documented in the service README files.

### 9.6 Go risk engine

```powershell
cd applications/backend/go/risk-engine
go test ./...
go run ./cmd/server
```

Health check: `http://localhost:8081/health`.

Example evaluation request:

```powershell
Invoke-RestMethod -Method Post `
  -Uri http://localhost:8081/v1/risk/evaluate `
  -ContentType 'application/json' `
  -Body '{"transactionId":"demo-001","customerId":"customer-001","amountMinor":50000,"currency":"EUR"}'
```

### 9.7 Go fraud stream / analytics service

```powershell
cd applications/backend/go/fraud-stream-consumer
go test ./...
go run ./cmd/fraud-stream-consumer
```

The HTTP listener defaults to port `8090`. Available routes include `/health`, `/v1/analytics/graph` and `/v1/analytics/risk`.

### 9.8 Go reconciliation engine

```powershell
cd applications/backend/go/reconciliation-engine
go test ./...
go run ./cmd/reconciliation-engine
```

Example API: `POST http://localhost:8085/api/v1/reconciliation/compare`.

### 9.9 Java Spring Boot services

Each Java service is an independent Maven module. Start the required data and identity dependencies first, then run a service from its module folder:

```powershell
cd applications/backend/java/account-service
mvn spring-boot:run
```

Repeat with the relevant folder for:

- `ledger-service` — port 8083
- `transaction-service` — port 8084
- `payment-service` — port 8086
- `compliance-service` — port 8087
- `treasury-service` — port 8089

The `account-service` listens on port 8082. Confirm database, Keycloak issuer and Kafka environment settings for each module before running the service. Run Maven tests from the relevant module with `mvn test`.

## 10. Identity, roles and demo users

### 10.1 Keycloak realm

- Keycloak base URL: `http://localhost:8180`
- Realm: `onestopbank`
- Realm configuration: `platform/identity/keycloak/realm-onestopbank.json`
- OIDC discovery: `http://localhost:8180/realms/onestopbank/.well-known/openid-configuration`

The realm configuration defines the frontend clients and role model. The local frontend clients include:

- `onestopbank-angular-admin`
- `onestopbank-react-customer`

The JavaScript customer application has its own documented client configuration. Follow its application README when enabling it.

### 10.2 Realm roles

| Role | Intended use |
|---|---|
| `CUSTOMER` | Customer-facing application access |
| `BANK_OPERATOR` | Standard bank operator workflows |
| `RISK_ANALYST` | Risk review and investigation tasks |
| `COMPLIANCE_OFFICER` | Compliance and AML/KYC workflows |
| `ADMINISTRATOR` | Administrative capabilities |
| `OPERATIONS_ANALYST` | Operations and payment investigation capabilities |

The required role depends on each route and API policy. Role names in the realm are not a replacement for server-side endpoint authorization.

### 10.3 Create a local demo user

1. Open `http://localhost:8180/admin/`.
2. Sign in with the local Keycloak administrator credentials configured in `.env` (`KEYCLOAK_ADMIN` and `KEYCLOAK_ADMIN_PASSWORD`).
3. Select the `onestopbank` realm.
4. Open **Users → Create new user** and create a synthetic demo user.
5. Set a password under **Credentials** and make it non-temporary for local demonstrations.
6. Assign only the realm role needed for the demo under **Role mapping**.
7. Use the same username/password in the frontend's Keycloak sign-in flow.

There is no universal hard-coded Angular or React customer login. Create your own local demo credentials and never publish them in this repository.

## 11. Main business and technical workflows

### 11.1 Transfer and ledger lifecycle (conceptual path)

```mermaid
sequenceDiagram
    actor Customer
    participant UI as Customer UI
    participant KC as Keycloak
    participant BFF as Banking BFF
    participant TX as Transaction Service
    participant RISK as Risk/Fraud Services
    participant COMP as Compliance Service
    participant LEDGER as Ledger Service
    participant K as Kafka

    Customer->>UI: Sign in and submit transfer details
    UI->>KC: OIDC Authorization Code + PKCE
    KC-->>UI: Access token
    UI->>BFF: Authenticated API request
    BFF->>BFF: Validate JWT / request shape
    BFF->>TX: Transfer request (when connected)
    TX->>RISK: Risk evaluation
    RISK-->>TX: Decision + reason codes
    TX->>COMP: Compliance screening (when connected)
    COMP-->>TX: Screening result
    TX->>LEDGER: Reserve/post ledger movement (when connected)
    LEDGER-->>TX: Durable ledger outcome
    LEDGER->>K: Publish outbox event
    K-->>BFF: Event bridge / downstream consumers
    BFF-->>UI: Status / presentation update
```

This sequence describes the intended integration path. The current BFF transfer-validation route explicitly returns a validation result and does not submit a transfer. For a live demo, distinguish the modules that you have started and connected from the integration path represented by the architecture.

### 11.2 Idempotency and duplicate requests

A caller supplies an idempotency key with a money-movement command. The service should persist the key, request fingerprint and resulting state so a retry with the same key and payload can return the original result. Reusing the key with a different payload must be rejected. This is a key correctness pattern when clients, gateways or brokers retry after network failures.

### 11.3 Outbox, inbox and Kafka processing

1. Persist a business change and outbox record within the same database transaction.
2. A publisher reads pending outbox rows and sends versioned events to Kafka.
3. Consumers validate the event envelope and process it idempotently.
4. Successful processing is acknowledged/committed according to the consumer implementation.
5. Failed messages can be routed to a dead-letter topic or recovery path for inspection and controlled replay.

At-least-once delivery means a consumer can see a message more than once. Idempotency and durable deduplication are required for side effects.

### 11.4 Fraud decision and model governance

The fraud area separates deterministic rule-based signals from experimental ML inference. The repository includes model evaluation, registry lifecycle, champion/challenger concepts, prediction logging and drift/PSI monitoring foundations. Model governance should be discussed as a control framework: model candidates are evaluated, a current champion is tracked, predictions can be associated with outcomes, and drift indicators can be reviewed. Do not present synthetic model scores as measured production performance.

### 11.5 Compliance case handling

The compliance domain represents KYC review, AML alert generation, case investigation and SAR draft preparation. It is designed to support a controlled analyst workflow with role boundaries and audit records. It does not submit regulatory reports or provide verified customer identity checks through an external vendor.

### 11.6 Operations and monitoring

The operational experience uses service health endpoints, Prometheus metrics, Grafana dashboards, OpenTelemetry collector configuration and alert definitions to make the platform's technical behaviour easier to inspect. Dashboards are useful for a demonstration, but a production SLO requires live traffic, calibrated thresholds and observed service-level measurements.

## 12. API and integration entry points

### 12.1 Banking BFF endpoints

The BFF implementation includes these documented entry points:

| Method | Path | Purpose | Access |
|---|---|---|---|
| `GET` | `/health/live` | Process liveness | Public |
| `GET` | `/health/ready` | Readiness, including Redis state when required | Public |
| `GET` | `/metrics` | Prometheus-format request metrics | Internal/monitoring |
| `GET` | `/api/v1/session` | Current authenticated subject and role claims | Authenticated |
| `POST` | `/api/v1/transfers/validate` | Validate transfer request shape and basic rules | Authenticated; validation only |
| `GET` | `/api/v1/events/stream` | Authenticated server-sent event stream | Authenticated |
| `POST` | `/internal/v1/events` | Internal event ingestion | Protected by ingestion token/configuration |
| `GET` | `/api/v1/operations/ping` | Demonstration operations authorization check | `ADMINISTRATOR` or `COMPLIANCE_OFFICER` |
| `*` | `/api/v1/proxy/{service}/{path}` | Allowlisted proxy to configured upstreams | Authenticated; role checks for operations upstreams |
| `*` | `/api/v1/open-banking/...` | Open Banking consent/API foundation | Authenticated |

The transfer validation response explicitly includes a note that the endpoint does not submit a payment. Consult `api-contracts/banking-bff-openapi.yaml` and the BFF source for exact schemas.

### 12.2 Fraud intelligence endpoints

The Python service exposes a broader set of fraud, feature, governance and monitoring endpoints. Examples include:

- `GET /health`
- `POST /v1/fraud/score`
- `POST /v1/fraud/ml-score`
- `GET /v1/fraud/customers/{customer_id}/activity`
- `GET /v1/fraud/governance/models`
- `POST /v1/fraud/governance/models`
- `POST /v1/fraud/governance/models/{version}/promote`
- `POST /v1/fraud/governance/models/{version}/rollback`
- `GET /v1/fraud/governance/audit`
- `POST /v1/fraud/monitoring/drift`
- `POST /v1/fraud/serving/score`
- `POST /v1/fraud/features/events`
- `GET /v1/fraud/features/customers/{customer_id}`
- `GET /metrics`

Open `/docs` on the running service for the current generated OpenAPI specification. Some governance endpoints require a configured governance API key.

### 12.3 Event topics

The repository uses versioned event envelopes and topic constants for banking domains. Example topics referenced by the platform include:

- `banking.account.events`
- `banking.transaction.events`
- `banking.payment.events`
- `banking.risk.events`
- `banking.fraud.risk-decisions`
- Domain-specific dead-letter topics for failed processing paths

The actual topics required for a given local scenario depend on which publishers and consumers are started. Use `scripts/kafka/create-topics.sh` where applicable and inspect the topic names in the service environment configuration before launching a consumer.

## 13. Screenshots and product tour

The repository should contain screenshots captured from the actual running applications. One customer-facing OneStopBank UI reference image is included below; it is a visual reference supplied during project work and should be refreshed with a screenshot of the current React portal before presenting the final release as a complete UI tour.

### Customer-facing experience reference

![OneStopBank customer-facing UI reference](docs/screenshots/customer-portal-reference.png)

*Reference image of the customer-facing OneStopBank experience. This image is illustrative and does not establish that the current React portal is connected to live banking APIs.*

### Recommended screenshots to add

Capture screenshots from your own running local environment and save them in `docs/screenshots/` using these filenames. Do not use mock screenshots to claim that an API or integration is working.

| Suggested filename | Screen to capture | Why it matters |
|---|---|---|
| `react-customer-dashboard.png` | Current React customer portal landing/dashboard | Shows the customer channel and visual design |
| `angular-operations-dashboard.png` | Angular administrator/operator dashboard | Shows the employee experience |
| `angular-payment-operations.png` | Payment operations or control-center workflow | Shows the operational domain |
| `angular-compliance-workspace.png` | Compliance case or AML/KYC workspace | Shows compliance workflow presentation |
| `keycloak-realm-roles.png` | Keycloak `onestopbank` realm role list (hide usernames/emails) | Shows the identity/role configuration |
| `kafka-ui-topics.png` | Kafka UI topic/consumer view | Shows event infrastructure running |
| `grafana-platform-health.png` | OneStopBank platform-health dashboard | Shows operational observability |
| `grafana-fraud-monitoring.png` | Fraud/MLOps dashboard | Shows risk and model telemetry |
| `prometheus-targets.png` | Prometheus targets view | Shows configured metrics scrape targets |
| `fraud-api-swagger.png` | Fraud service Swagger UI at `/docs` | Shows API surface |

When screenshots are added, embed them in this section with Markdown, for example:

```markdown
![React customer dashboard](docs/screenshots/react-customer-dashboard.png)
```

Before sharing screenshots publicly, remove or blur access tokens, email addresses, customer data, transaction references, account numbers, internal hostnames and secrets.

## 14. Testing and quality checks

The repository contains multiple levels of testing assets:

| Layer | Tools / assets | What they are intended to validate |
|---|---|---|
| Java unit/integration | JUnit 5, Spring Boot Test, H2 test dependencies | Domain and API behaviour in Java modules |
| Go tests | `go test ./...` | Go service and package behaviour |
| Python tests | `pytest` | Fraud/risk service rules and API behaviour |
| Node tests | `node:test`, Vitest | Event bridge, BFF and JavaScript behaviour |
| React tests | Vitest, Testing Library | React component and UI behaviour |
| Browser tests | Playwright, Cypress | Browser-level customer and admin journeys |
| Contract tests | `testing/contract/validate_contracts.py` | Schema and API/event contract consistency |
| Performance tests | k6, JMeter | Load/soak scenario assets and baseline workflows |
| Static validation | `scripts/validate-project.py` | Repository metadata/configuration consistency |
| Security checks | Trivy workflow/scripts, dependency workflows | Image, filesystem, misconfiguration and supply-chain scanning foundations |

### Repeat the release verification suite

From a Bash-capable terminal (Git Bash, WSL or Linux/macOS):

```bash
./scripts/release-verify.sh
```

The script runs the checks for which local tools are available. It deliberately does not install dependencies or silently download missing toolchains.

### Useful focused commands

```bash
# Static metadata/config validation
python scripts/validate-project.py

# API/event contracts
python testing/contract/validate_contracts.py

# Python fraud service
cd applications/backend/python/fraud-ml-service
python -m pytest -q tests

# Kafka event bridge
cd applications/backend/node/kafka-event-bridge
npm install
npm test

# Vanilla JavaScript customer app
cd applications/frontend/javascript-customer
npm test

# React customer app
cd applications/frontend/react-customer
npm install
npm run typecheck
npm run build

# Angular operations app
cd applications/frontend/angular-admin
npm install
npm run build
```

### Recorded verification snapshot

The Phase 74 release notes recorded the following results in the packaging workspace: static project validation passed; API contract validation passed; the fraud ML pytest suite reported 39 passing tests; Kafka event bridge Node tests reported 28 passing tests; customer JavaScript tests reported 9 passing tests; and Go reconciliation tests passed.

The same release notes explicitly recorded that all Java Maven/JUnit suites, React and Angular production builds, live PostgreSQL/Kafka/Redis integration, Docker image builds, Helm/Kubernetes/Terraform deployment, browser E2E, load/chaos tests, external payment rails and regulatory/security certification had not all been verified. Re-run checks on the current branch before using the repository as evidence of a current passing build.

## 15. Observability and operations

### Metrics and dashboards

- Prometheus scrapes configured HTTP metrics endpoints.
- Grafana provisioning includes platform-health and risk/fraud dashboards.
- The Banking BFF exposes request counters and latency histograms on `/metrics`.
- The Python fraud service exposes request, latency and scoring metrics.
- Redis and Kafka exporters expose infrastructure metrics.
- OpenTelemetry Collector configuration provides OTLP receiver and telemetry pipeline foundations.

### Operational checks

```powershell
# Container state
docker compose ps -a

# Kafka broker logs
docker compose logs --tail=100 kafka

# Kafka UI logs
docker compose logs --tail=100 kafka-ui

# Keycloak logs
docker compose logs --tail=100 keycloak

# Grafana logs
docker compose logs --tail=100 grafana

# Check common local ports
Test-NetConnection localhost -Port 5173
Test-NetConnection localhost -Port 4200
Test-NetConnection localhost -Port 8180
Test-NetConnection localhost -Port 8080
Test-NetConnection localhost -Port 9092
Test-NetConnection localhost -Port 3001
```

A reachable TCP port proves only that something is listening. It does not prove a successful business workflow, database migration, valid authentication or correct financial result.

## 16. Security principles

The project includes or documents the following security-oriented controls:

- Centralized identity through Keycloak and OIDC.
- Authorization Code Flow with PKCE for browser clients.
- JWT issuer/JWKS validation foundations in the BFF and Spring resource servers.
- Explicit role names and role-gated operations examples.
- CORS allowlists and security headers in the BFF.
- Zod request validation and bounded request payloads.
- Private event ingestion token for BFF internal event submission.
- Governance-key protection for sensitive model-governance operations.
- Environment-based configuration examples and secret templates.
- Vault/External Secrets and cloud workload identity deployment templates.
- Security workflows, SBOM and image-signing/provenance foundations.

### Local security rules

1. Never commit `.env`, passwords, tokens, private keys, certificates or real data.
2. Replace all example credentials before exposing any service beyond localhost.
3. Do not expose local PLAINTEXT Kafka to an untrusted network.
4. Use synthetic customer identities and non-real funds for demonstrations.
5. Validate ownership and authorization inside backend services, not only in the UI or BFF.
6. Do not treat demo OIDC configuration as a production identity deployment.
7. Run dependency, container, secret and infrastructure scans before release.

## 17. Deployment and infrastructure foundations

The repository contains deployment assets in addition to the local Compose stack:

- Dockerfiles and Compose service definitions.
- A production-oriented Compose override and production environment template.
- Kubernetes base manifests, health probes, resource settings, HPA and PodDisruptionBudget examples.
- Kustomize overlays for AWS EKS and Azure AKS.
- A reusable Helm chart for Spring services.
- Terraform foundations for AWS and Azure resources.
- Argo CD GitOps application manifests.
- Vault Agent, External Secrets and workload identity templates.
- GitHub Actions workflows for validation, security, service CI, image release and deployment checks.

These are deployment foundations and examples. They require environment-specific configuration, secrets, cloud account permissions, cluster policies and end-to-end validation. Repository presence does not mean a cloud environment has been provisioned or a production rollout completed.

## 18. Implementation boundaries and honest scope

This project is most valuable when its implementation status is explained accurately.

| Area | What the repository demonstrates | What must not be assumed |
|---|---|---|
| Customer frontend | Customer UI and OIDC integration foundation | That every screen reads real customer records from backend services |
| Transfer UI/BFF | Input validation and gateway contract | That the validation endpoint transfers money |
| Ledger | Double-entry and outbox design foundations | That all services are connected to a production ledger or external bank account |
| Payment/card | Payment lifecycle and merchant/card domain foundations | That card-network authorization, clearing or payout is live |
| Kafka | Broker, topics, consumers and at-least-once event patterns | Exactly-once external side effects or guaranteed end-to-end event delivery in every environment |
| Fraud ML | Model experimentation, governance and monitoring foundations | Production-validated fraud accuracy or automatic payment decisions |
| AML/KYC | Alert, case and SAR-draft workflow foundations | Live identity verification, sanctions screening or regulatory filing |
| Open Banking | Consent and provider API foundations | Live connectivity to external banks or regulated data providers |
| Treasury/FX | Calculation and domain foundations | Live market prices, real liquidity management or bank settlement |
| Observability | Instrumentation and dashboard configurations | Measured production SLOs or completed operational certification |
| Kubernetes/Terraform | Deployment manifests and IaC examples | A provisioned, secure, highly available cloud deployment |
| Security | Authentication, role and supply-chain foundations | Completed penetration testing, PCI DSS certification or regulatory approval |

A full production program would additionally require threat modeling, independent security review, penetration testing, secrets management, encryption-in-transit and at-rest configuration, high-availability architecture, disaster recovery, data retention and privacy controls, external provider certification, reconciliation operations, compliance/legal review, capacity tests and ongoing operational ownership.

## 19. Suggested demonstration scenarios

These scenarios are designed for a technical interview, manager review or portfolio walkthrough. Use synthetic data only.

### Scenario A — Customer experience and identity

1. Start Keycloak and the React portal.
2. Show the public customer landing page.
3. Sign in with a locally created user in the `onestopbank` realm.
4. Explain OIDC Authorization Code + PKCE and the role claim used by the client.
5. Show which data is illustrative and which API calls are connected in the current environment.

### Scenario B — Risk evaluation

1. Start the Go risk engine and Python fraud API.
2. Call the Go `/v1/risk/evaluate` endpoint with a synthetic transaction.
3. Open the FastAPI Swagger UI and demonstrate rule-based scoring.
4. Explain reason codes, feature inputs and the distinction between deterministic rules and experimental ML.
5. State explicitly that the output is decision support, not an independently authorized payment decision.

### Scenario C — Event streaming and recovery

1. Start Kafka and Kafka UI.
2. Inspect the configured banking topics.
3. Start the relevant event publisher/consumer services.
4. Explain the outbox/inbox pattern and at-least-once delivery.
5. Demonstrate how idempotency and dead-letter handling protect the workflow from duplicate or poison messages.

### Scenario D — Operations and compliance

1. Sign in to the Angular console with an appropriately role-mapped demo user.
2. Show the operations, risk or compliance workspace that is available in the current build.
3. Explain role-based access and why the backend must independently authorize requests.
4. Open Grafana and Prometheus to explain service metrics, alerts and operational signals.
5. Separate configured dashboards from live, verified service-level results.

### Scenario E — Architecture and engineering quality

1. Walk through the monorepo structure and the separation between domain services.
2. Explain why Java, Go, Python and TypeScript are used for different components.
3. Discuss ledger invariants, idempotency, outbox/inbox and eventual consistency.
4. Show API contracts, tests, CI workflows and infrastructure-as-code assets.
5. Close with the known limitations and the production-hardening plan.

## 20. Roadmap and further engineering

High-value next steps for a more complete and production-like implementation include:

1. **End-to-end integration:** start all required services together and verify account, transfer, ledger, payment, compliance, fraud and notification flows against a controlled database and broker.
2. **Frontend integration:** connect current React and Angular screens to authenticated backend APIs, add token refresh/interceptors, server-side ownership checks and reliable loading/error states.
3. **Financial invariants:** add property-based and concurrency tests for balanced journals, idempotency, duplicate commands and race conditions.
4. **Messaging resilience:** validate outbox polling, inbox deduplication, retry policies, DLQ replay, schema evolution, consumer lag and event retention under failures.
5. **Security:** complete threat models, service-to-service authentication, secret rotation, TLS, Kafka ACLs, authorization audits, penetration tests and vulnerability remediation.
6. **Data and privacy:** enforce data minimization, retention, audit integrity, encryption, backup/restore and privacy workflows.
7. **External integrations:** use sandbox-certified payment, card, FX, Open Banking and compliance providers only after legal and security review.
8. **Operational readiness:** execute load/soak/chaos tests, measure SLOs, rehearse disaster recovery and document on-call procedures.
9. **Cloud deployment:** validate Terraform, Kubernetes, Helm, workload identity, ingress, network policies, secrets and deployment rollback in a dedicated non-production cloud account.

## 21. Documentation index

The repository contains detailed material beyond this root README. Useful starting points include:

| Area | Documentation |
|---|---|
| Final architecture and release notes | `documentation/release/phase-74-final-release.md` |
| Architecture/demo checklist | `documentation/release/architecture-and-demo-checklist.md` |
| Windows local first run | `documentation/local-development/windows-first-run.md` |
| React Docker startup | `documentation/local-development/react-customer-docker-start.md` |
| Keycloak realm | `platform/identity/keycloak/README.md` |
| Keycloak hardening | `platform/identity/keycloak/production-hardening.md` |
| Banking BFF API | `api-contracts/banking-bff-openapi.yaml` |
| Outbox and Kafka | `documentation/architecture/outbox-and-kafka.md` and phase-specific architecture notes |
| Fraud ML service | `applications/backend/python/fraud-ml-service/README.md` plus advanced ML/governance/monitoring/serving READMEs |
| Go backend services | `applications/backend/go/README.md` |
| Deployment and CI/CD | `documentation/phase-73-deployment-cicd.md` |
| Security and DevSecOps | `documentation/phase-70-enterprise-security.md`, `documentation/security/` and `platform/security/` |
| Performance engineering | `documentation/performance/` and `tests/performance/` |
| Test strategy | `testing/strategy.md` |

---

## About this project

OneStopBank Enterprise is intended to show the engineering thinking behind a complex financial-services platform: clear service boundaries, careful treatment of money movement, secure identity, observable event-driven workflows and explicit operational limitations.

**Built as a software engineering portfolio and learning platform. Not for real financial transactions or production banking use.**
