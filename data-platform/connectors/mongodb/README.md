# MongoDB customer-document projection

Recommended driver: MongoDB Java Sync Driver or Spring Data MongoDB. Consume sanitized `CustomerProfileChanged` and `KycEvidenceUpdated` events and maintain a document-oriented read model. Enable replica-set transactions only where needed, schema validation, encryption at rest, TLS, least-privilege roles and TTL indexes for temporary evidence metadata. Binary KYC evidence should live in encrypted object storage, not arbitrary document fields.
