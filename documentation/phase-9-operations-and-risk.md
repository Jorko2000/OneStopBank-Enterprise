# Phase 9 — Enterprise operations and risk management

## Delivered

### Transaction risk-review operations
- `GET /api/v1/operations/risk-reviews?page=0&size=30` returns the manual-review queue.
- `POST /api/v1/operations/risk-reviews/{id}/decision` records an APPROVE or REJECT decision and requires a reason.
- Queue access is restricted to RISK_ANALYST, BANK_OPERATOR, ADMINISTRATOR, and COMPLIANCE_OFFICER.
- Decision submission is restricted to RISK_ANALYST and ADMINISTRATOR.
- Reviewer subject, decision, reason, and timestamp are stored in `transfer_review_audit`.
- Transfer review metadata is stored on the transfer record.

### Account operations
- `POST /api/v1/operations/accounts/{accountId}/freeze`
- `POST /api/v1/operations/accounts/{accountId}/unfreeze`
- Both operations require BANK_OPERATOR or ADMINISTRATOR and a documented reason.
- Account state changes and audit events are committed in one database transaction.
- A frozen account cannot be debited or credited by the ledger domain methods.

### Compliance audit view
- `GET /api/v1/operations/audit?page=0&size=30`
- Audit history is restricted to COMPLIANCE_OFFICER and ADMINISTRATOR.
- Account freeze/unfreeze operations are recorded in the ledger database audit table.

### Angular operations console
- Live risk-review queue from the transaction service.
- Approve/reject actions with mandatory rationale.
- Live account-operations audit trail.
- Keycloak role-aware route guard and authenticated API requests.

## Local setup
1. Run PostgreSQL and Keycloak.
2. Start the ledger service on port 8083 and transaction service on port 8084.
3. Create an operator user in Keycloak and assign one or more of:
   `RISK_ANALYST`, `BANK_OPERATOR`, `COMPLIANCE_OFFICER`, `ADMINISTRATOR`.
4. Run Angular:
   `cd applications/frontend/angular-admin && npm install && npm start`
5. Open `http://localhost:4200`.

## Important operational limitations
- An APPROVE decision changes a manual-review transfer to `APPROVED` and records the review decision. It does not itself post the transfer to the ledger. A durable, separately authorized posting/recovery worker is still required. Do not describe this review approval as a completed payment.
- Risk-review decisions are audited in `transfer_review_audit`. The current compliance audit API exposes account freeze/unfreeze audit events from the ledger service; a unified cross-service audit query is not implemented yet.
- Account freeze/unfreeze endpoints are implemented, but the Angular screen currently focuses on risk review and audit viewing; a dedicated account-management UI remains future work.
- Customer management, KYC, sanctions screening, dual control/four-eyes approval, case management, evidence attachments, and regulatory reporting are not implemented.
- Role guards in Angular are navigation conveniences only. The Java services enforce authorization independently.
- The project uses local HTTP and local Keycloak development settings. Production deployment requires TLS, hardened identity configuration, service identity, secret management, rate limiting, and security review.
- Maven is not available in the generation environment, so Java compilation and end-to-end tests were not executed. Run `mvn test` in each Java service before relying on this phase.
