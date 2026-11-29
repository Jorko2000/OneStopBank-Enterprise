# Service Catalog and Ownership

| Service | Language | Initial port | Owns |
|---|---|---:|---|
| account-service | Java | 8082 | account metadata and status |
| ledger-service | Java | 8083 | journal entries, postings and ledger balances |
| transaction-service | Java | 8084 | transfer orchestration and transaction lifecycle |
| risk-engine | Go | 8081 | risk evaluation requests |
| fraud-ml-service | Python | 8001 | model inference metadata |

Planned service ports must be centrally registered before implementation. Do not reuse
ports or expose internal services publicly by default.

## Contract rules

- REST contracts are described with OpenAPI.
- Event contracts are described with AsyncAPI or a schema registry.
- Use UUID/ULID identifiers and UTC timestamps.
- Include correlationId, causationId, eventId, eventVersion and occurredAt in events.
- Use integer minor units for monetary amounts and explicit ISO 4217 currency codes.
- Do not place secrets, full card numbers or authentication tokens in events or logs.
