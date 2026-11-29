# Phase 36 — Unified Frontend Integration

## Goal

Connect the Vanilla JavaScript customer application, React customer portal, and Angular operations console through one authenticated Node.js Banking BFF. The BFF becomes the only browser-facing API origin for these applications.

## Port allocation

| Component | Local port | Purpose |
|---|---:|---|
| Node.js Banking BFF | 8091 | Authentication, authorization, gateway |
| Go fraud analytics | 8090 | Graph and risk analytics upstream |
| React customer portal | 5173 | Customer experience |
| Vanilla JavaScript customer app | Vite default | Customer experience |
| Angular operations console | 4200 | Internal operations experience |
| Keycloak | 8180 | OIDC identity provider |

The port split fixes the previous 8090 collision between the Node BFF and Go analytics service.

## Gateway routing

The BFF exposes `/api/v1/proxy/{service}/{relative-path}` for four configured upstream names: `accounts`, `transactions`, `compliance`, and `analytics`. It verifies the incoming bearer token before forwarding, forwards the original authorization header and selected content/idempotency headers, applies a 10-second upstream timeout, and blocks unknown upstream names and path traversal. Operations upstreams require one of `ADMINISTRATOR`, `COMPLIANCE_OFFICER`, or `OPERATIONS_ANALYST`.

React and Angular development servers proxy `/api` to `http://localhost:8091`. The Vanilla JavaScript app uses `VITE_BANKING_BFF_URL=http://localhost:8091`. The Angular operations service rewrites its existing service URLs to gateway paths.

## Shared API contract

`api-contracts/banking-bff-openapi.yaml` documents the gateway's health, session, and proxy surface. It is a contract baseline; the underlying Java service endpoints still determine the response DTOs.

## Configuration

Copy `applications/backend/node/banking-bff/.env.example` into the BFF runtime environment. Set `OIDC_ISSUER` and `OIDC_AUDIENCE` to values matching the Keycloak realm and BFF client/audience configuration. Configure the four upstream URLs for the deployment environment. The BFF uses port 8091 by default.

## Security and limitations

- Browser applications must use Keycloak Authorization Code Flow with PKCE.
- The BFF validates JWT issuer, audience, signature, and expiry before proxying.
- The BFF forwards the bearer token so downstream services can enforce their own authorization; do not disable downstream authorization.
- CORS allowlists are not an authentication mechanism.
- The gateway currently has a fixed service allowlist and path traversal guard, but does not yet implement per-route request schemas, response DTO normalization, circuit breakers, distributed rate limiting, or service-specific scopes.
- The proxy forwards request bodies as JSON; file uploads and streaming endpoints are not supported by this starter.
- A successful gateway build and real Keycloak/upstream end-to-end run still need to be performed in an environment with dependencies and services running.
