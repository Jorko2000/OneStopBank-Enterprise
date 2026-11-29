# Phase 48 — Card Processing and Network Acceptance Foundations

## Scope

This phase extends the existing Payment Service card/payment domain with explicit card lifecycle operations and database foundations for merchant terminals, network-token references, and authorization audit records.

## Card lifecycle

Supported states are `ACTIVE`, `FROZEN`, `BLOCKED`, `EXPIRED`, and `CLOSED`.

- `ACTIVE` cards can enter the existing authorization workflow.
- `FROZEN` cards can be unfrozen by their owner using the existing freeze workflow.
- `BLOCKED`, `EXPIRED`, and `CLOSED` cards cannot be unfrozen through that workflow.
- `BLOCKED` cards represent a risk/issuer block; `CLOSED` is terminal.
- The service exposes owner-scoped `POST /api/v1/cards/{id}/block` and `/close` operations.

## Acceptance infrastructure schema

Flyway migration `V3__card_lifecycle_and_network_acceptance.sql` adds:

- `merchant_terminals`: merchant-owned terminal references and operational state.
- `card_network_token_refs`: references to tokens held by an external network/token vault.
- `card_authorization_audit`: approved/declined decision history, entry mode, reason code, amount and terminal association.

The existing card authorization endpoint continues to perform the domain-level card limit and status checks. The new terminal/token/audit tables are schema foundations; a live acquirer/network adapter and writes to the authorization audit table are not wired in this phase.

## PCI and sensitive-data boundary

This implementation deliberately does not collect or persist PAN, CVV/CVC, PIN, track data, or raw EMV cryptograms. `provider_token_reference` is an opaque reference to a token managed by an external PCI-scoped provider. Do not substitute a PAN for this value. Production integration must use a PCI DSS-compliant card-data environment and certified tokenization/processor services. This repository is not a PCI DSS certification or a claim of compliance.

## API additions

- `POST /api/v1/cards/{id}/block`
- `POST /api/v1/cards/{id}/close`

Both operations use the authenticated subject and owner-scoped card lookup.

## Verification status

Static project validation and archive integrity checks are performed for the phase package. Maven and Docker availability determine whether a full Spring Boot/Flyway integration test can run; schema parsing alone is not a substitute for applying the migration against PostgreSQL.

## Remaining work

1. Add terminal registration and lifecycle administration APIs.
2. Persist authorization decision audit rows transactionally.
3. Add issuer/acquirer adapter interfaces and sandbox integration.
4. Add network-token provisioning and lifecycle callbacks.
5. Add processor certification, dispute/chargeback workflows, and end-to-end reconciliation.
6. Execute PostgreSQL migration tests and concurrent authorization tests.
