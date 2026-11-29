# Redis cache contract

- Cache only derived/read data; PostgreSQL ledger remains authoritative.
- Namespaces: `acct:v1:{customerId}`, `limits:v1:{customerId}`, `ratelimit:v1:{subject}:{route}`.
- Use bounded TTLs (30–120 seconds for account summaries; 60 seconds for reference data).
- Never cache access tokens, CVV/PIN, full PAN, passwords or mutable available-balance decisions.
- Invalidate after committed domain events; tolerate cache loss and stampede with single-flight/short jitter.
