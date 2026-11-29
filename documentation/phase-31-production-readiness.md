# Phase 31 — Production Readiness and Operational Hardening

## Delivered

### Analytics API hardening
- Configurable allowlisted browser origins via `ANALYTICS_ALLOWED_ORIGINS`.
- Preflight requests from unapproved origins are rejected with HTTP 403.
- Security response headers: `X-Content-Type-Options`, `X-Frame-Options`, `Referrer-Policy`.
- `Cache-Control: no-store` for sensitive analytics responses.
- HTTP read, write, idle and header-size limits.
- Bounded graceful HTTP shutdown on process termination.

### Container hardening
- Compliance service runtime now runs as UID 10001 rather than root.
- Existing backend Java, Go and Python images were reviewed; most already use non-root runtime users.
- Docker Compose local profile now includes explicit memory ceilings and restart policies for core dependencies/services.
- Analytics CORS origins and fraud/AML thresholds are documented in `.env.example`.
- `.env` remains ignored by Git; do not commit local credentials.

## Operational checklist

1. Copy `.env.example` to `.env` and replace every placeholder before starting local services.
2. Keep local Compose ports bound to loopback or protected developer networks; do not expose the demo stack directly to the public internet.
3. Use TLS, managed secrets, private Kafka listeners with SASL/SCRAM or mTLS, and database least-privilege users outside local development.
4. Configure backups and test restore procedures for PostgreSQL and persistent journals.
5. Monitor Kafka consumer lag, DLQ growth, outbox backlog, database pool saturation, disk usage and alert delivery.
6. Run dependency, image and infrastructure scans before each release.
7. Validate restore, rollback and disaster-recovery procedures in a staging environment.

## Explicit production gaps

- The Go fraud analytics endpoints still do not validate Keycloak JWTs themselves. CORS is a browser policy, not authentication. Keep the endpoint on a private trusted network or place it behind an authenticated gateway before any shared deployment.
- The local Kafka configuration uses PLAINTEXT and is for development only.
- Several demo credentials/defaults remain in Compose fallbacks for local convenience; production must use a secret manager and fail closed.
- JSONL analytics journals are single-node demo persistence, not a replicated durable analytics database.
- Full end-to-end tests, container image builds, load tests, penetration tests and disaster-recovery exercises have not been run in this environment.
- Compose memory limits are starting guardrails, not capacity planning.

## Verification

Static validation covers Compose YAML, Maven POM XML, JSON configuration, Go formatting and Python regression tests. It does not substitute for runtime deployment or security testing.
