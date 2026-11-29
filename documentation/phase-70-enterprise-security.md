# Phase 70 — Enterprise Security Hardening

## Delivered

- Transaction service now validates JWT issuer, standard time/signature constraints and a configurable audience (`APP_SECURITY_JWT_AUDIENCE`, default `onestopbank-api`).
- API security is stateless and retains deny-by-default authentication.
- Added HSTS, frame denial, content-type protection and no-referrer policy headers.
- CORS remains explicit and now supports correlation and W3C trace headers.
- Payment replay has a stricter method-level role gate: `ADMINISTRATOR` or `OPERATIONS_ANALYST` only.
- Added the `OPERATIONS_ANALYST` realm role to the local Keycloak realm.
- Added production hardening, role model, secret-management and operational verification guidance.

## Important deployment requirement

The JWT audience validator requires the access token to contain `onestopbank-api` (or the configured audience). Configure an appropriate Keycloak audience mapper/client scope and verify the issued token before deploying. This repository does not silently disable audience validation when the claim is absent.

HSTS should be enabled only when requests are served over HTTPS through a correctly configured trusted ingress. Local HTTP development may show browser HSTS behavior differences; use a local profile or HTTPS dev proxy where needed.

## Security boundary

This phase hardens the transaction service and documents the platform baseline. It does not claim every microservice has identical JWT validation, all customer ownership checks have been audited, secrets are actually provisioned, or a penetration test has passed. Those are release acceptance tasks in Phase 74.
