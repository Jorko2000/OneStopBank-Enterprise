# OneStopBank application security baseline

## Authentication and tokens

- APIs accept signed JWT access tokens only; validate signature, issuer, expiry/not-before and configured audience.
- Browser clients use Authorization Code + PKCE S256. Do not use implicit flow or password grant.
- Service-to-service calls use separate confidential workload identities; do not forward customer tokens as service credentials.
- Keep access-token lifetime short and rotate signing keys through Keycloak's supported key lifecycle.

## Authorization

- Deny by default. Grant roles at controller/method level and enforce customer ownership in the application service/repository query.
- Payment replay is restricted to `ADMINISTRATOR` and `OPERATIONS_ANALYST`; compliance read/investigation role does not imply replay permission.
- High-risk actions require maker-checker separation, reason capture and immutable audit events.
- Never trust role, actor, customer or account identifiers supplied in request bodies when a signed token claim is available.

## API and browser controls

- Stateless bearer-token APIs; CSRF is disabled only for these APIs and must be reconsidered if cookie authentication is introduced.
- CORS origins are explicit configuration values. Never use `*` with credentials.
- Security headers include HSTS, `X-Content-Type-Options` and `X-Frame-Options: DENY`; TLS termination must be configured correctly before enabling HSTS in production.
- Validate request sizes, schemas, pagination limits and idempotency-key scope.

## Secrets and supply chain

- Use Vault or cloud secret manager for database, Redis, Kafka and OAuth client credentials.
- Do not put secrets in source, Docker build arguments, images, Helm values or logs.
- Pin container images by approved version/digest, scan dependencies/images, generate SBOMs and sign release artifacts.
- Run containers as non-root with read-only root filesystem where practical, dropped capabilities and restricted network policies.

## Data protection and audit

- Minimize sensitive data in logs and traces. Never log PAN, CVV, PIN, passwords, access tokens or full authentication headers.
- Encrypt transport and storage; define retention and deletion policies for customer and fraud data.
- Record privileged actions with actor subject, action, target, reason, timestamp and correlation ID. Protect audit storage from modification by application operators.

## Operational verification

- Test expired, wrong-issuer, wrong-audience, malformed and unsigned tokens.
- Test role boundaries and cross-customer resource access.
- Test CORS allow/deny behavior and security headers.
- Run dependency, container, secret and static-analysis scans in CI.
