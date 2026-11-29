# Phase 45 — Quality Engineering and Continuous Delivery

## Scope

This phase adds executable quality checks at the API contract and persistence boundaries. It deliberately distinguishes tests that can run without infrastructure from container-backed integration tests.

## Added coverage

- Banking BFF: Vitest + Ajv tests validate the shared JSON Schema for banking events, including valid events, unknown event types, missing subjects and forbidden top-level fields.
- Java account service: Testcontainers PostgreSQL integration test verifies transaction rollback and uniqueness constraints against PostgreSQL 16.
- Shared contracts: dependency-light Python checks assert required event-schema fields and critical OpenAPI routes.
- Quality gate: `scripts/quality-gate.sh` runs static validation, contract checks, BFF tests/build, JavaScript customer tests and Java account-service tests.
- React: coverage script is available through Vitest's V8 coverage provider.

## Run locally

Prerequisites: Python 3, Node.js 22+, npm, Java 21+, Maven (or add the Maven Wrapper), and Docker for Testcontainers.

```bash
python testing/contract/validate_contracts.py
cd applications/backend/node/banking-bff && npm install && npm test && npm run build
cd applications/backend/java/account-service && mvn test
```

Run the full quality gate from repository root with `bash scripts/quality-gate.sh`. The Java Testcontainers test is skipped automatically when Docker is unavailable.

## Contract testing strategy

The shared `shared/events/banking-event.schema.json` is the canonical event envelope. Producers and consumers must validate against it. HTTP consumer-driven Pact tests are a next increment; this phase does not claim that Pact brokers or provider verification are configured.

## CI guidance

Run fast unit and contract checks on every pull request. Run Testcontainers integration tests on Linux runners with Docker. Run Playwright/Cypress and performance tests in separate workflow jobs so failures can be diagnosed independently. Upload test reports and coverage as CI artifacts.

## Known limitations

- The quality gate is a local orchestration script, not a proof that every repository module compiles.
- Angular Karma/Jasmine unit-test runner setup and Pact provider verification remain follow-up work.
- Full Docker-based integration, browser E2E, and performance suites were not executed during artifact preparation.
