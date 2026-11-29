# Phase 56 — Payment Operations & Control Center

## Delivered
- Payment operations service with registration, status transition validation, filtering and bounded pagination.
- Optimistic version checks to reject stale concurrent operator actions.
- Append-only in-process audit events recording actor, timestamp, transition and reason.
- Explicitly authorized manual replay for FAILED and RECONCILIATION_REQUIRED payments only.
- SLA metrics for non-terminal payments older than a configurable threshold.
- Node test suite for lifecycle, audit, authorization, pagination, SLA and concurrency conflict behavior.

## Operational safety
Manual replay is denied unless `authorized: true` is supplied by the caller. This boolean is a domain seam for a trusted API authorization layer; it must never be accepted directly from an untrusted HTTP request. Production authorization should verify authenticated identity, roles, payment scope, dual control where applicable, and record the authorization decision.

## Production boundary
The repository and audit log in this phase are in-memory reference implementations. They are not durable across restarts and do not provide multi-instance consistency. Production should use PostgreSQL transactions, append-only audit permissions, optimistic SQL updates (`WHERE version = ?`), durable operator identity, and an authenticated operations API. The service is not exposed as a public HTTP endpoint in this phase. SLA metrics are calculated from payment creation time, not a complete business-calendar or per-rail SLA engine.
