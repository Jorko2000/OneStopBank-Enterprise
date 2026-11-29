# Phase 57 — Payment Operations Dashboard

## Delivered
A new standalone Angular 19 operator screen is available at `/payment-operations`, protected by the existing authenticated/operator route guards. It provides a payment queue, status and text filters, summary metrics, payment detail inspection, execution-event history, and a reason-required controlled replay action.

## API contract expected by the screen
The Angular `OperationsService` calls these transaction-service endpoints through the existing API gateway allowlist:

- `GET /api/v1/operations/payment-operations?page=0&size=50&status=...&search=...`
- `GET /api/v1/operations/payment-operations/summary`
- `GET /api/v1/operations/payment-operations/{paymentId}`
- `POST /api/v1/operations/payment-operations/{paymentId}/replay` with `{ reason, expectedVersion }`

Queue responses use the existing `Page<T>` shape. Summary returns `total`, `inProgress`, `failed`, and `overdue`. Detail returns payment identity, amount, currency, status, creation time, optimistic-lock version and event history.

## Security and operational requirements
The screen uses the existing Keycloak access token and operator route guard through `OperationsService`. UI gating is not a security boundary: the backend must enforce operator roles, maker-checker policy, reason validation, status eligibility, optimistic version matching, replay idempotency, rate limits and immutable audit logging. Replay must enqueue a recovery command; it must never directly mark a payment as settled.

## Integration boundary
This phase adds the frontend and client contract. It does not claim that the four payment-operations endpoints have been implemented by the transaction backend, nor that the page has been tested against live services. If the endpoints are absent, the UI will surface the API error. Backend persistence, endpoint implementation, gateway allowlist verification and end-to-end authorization testing remain integration work.
