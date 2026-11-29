# Phase 33 — Full-stack and polyglot technology expansion

## Objective

Close the gap between the originally selected technology breadth and the repository artifacts. This phase adds implementation examples and deployable configuration where appropriate while explicitly marking architectural adapters and optional profiles.

## Frontend

The customer portal is React 19 + TypeScript + Vite and already includes Material UI, Redux Toolkit, TanStack Query, React Hook Form, Zod, Recharts and i18next dependencies. Angular remains the operations console. Added `SpendingInsights` is a reusable Recharts component; its data is illustrative and must be replaced with customer-authorized API data. Playwright and Cypress smoke tests cover the signed-out portal journey.

## Backend

Added an Express/TypeScript BFF with Helmet, allowlisted CORS, Pino HTTP logging, Zod request validation, liveness/readiness endpoints and bounded JSON parsing. It intentionally validates transfer shape only. It does not implement identity verification or execute transfers. Do not route authenticated business traffic through it until JWT signature/issuer/audience validation and principal propagation are implemented.

## Data architecture

PostgreSQL remains the financial system of record. Concrete sample artifacts now exist for Oracle read-only account lookup, MongoDB customer-profile projection, Redis cache contract, Cassandra notification timeline, ClickHouse analytical events and Elasticsearch transaction index. These are separate projections/adapters; none may become an alternate ledger of record. Optional Docker Compose profiles prevent unnecessary resource consumption.

## Cloud and integration

Added Azure Terraform baseline for resource group, VNet/subnet, AKS and private PostgreSQL Flexible Server. AWS Terraform remains available in the existing project. Added gRPC protobuf event contract, RabbitMQ topology definitions, NATS JetStream stream configuration and Flink operating design. Flink is a documented profile rather than a claimed tested job.

## Validation and status

- Static JSON and XML validation performed on the added manifests.
- TypeScript source and frontend builds require dependency installation and are not claimed as executed in this environment.
- Terraform formatting/validation and cloud plan require Terraform CLI and Azure credentials; not executed here.
- Optional data stores and brokers are not started by default.
- No real Oracle, MongoDB, Cassandra, ClickHouse or Elasticsearch credentials/data are included.

## Production gates

Add schema registry/compatibility enforcement, JWT verification at the BFF, private networking and managed identities, secret manager wiring, TLS and broker authentication, data retention/deletion policies, projection replay/rebuild jobs, disaster recovery tests, penetration tests and measured performance SLOs before production use.
