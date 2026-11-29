# ADR 0002: Ledger Is the Financial Source of Truth

- Status: Accepted
- Decision: Only ledger-service may create posted journal entries and update ledger
  balances. Other services request postings through an authenticated contract.

## Rationale

A single authority prevents conflicting balance calculations and uncontrolled writes.
A double-entry ledger supports traceability and reconciliation.

## Consequences

- Account and transaction services maintain workflow state, not authoritative postings.
- Corrections are compensating journal entries, never destructive edits.
- Ledger schema changes require careful migration and compatibility planning.
