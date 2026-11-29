# Redis cache and coordination

Use Redis for bounded TTL account-summary caches, distributed rate-limit counters and short-lived coordination. Cache keys must include tenant and authorization scope. Never cache mutable balances without explicit invalidation/versioning; never use Redis as the ledger or durable idempotency authority. Enable ACLs, TLS, memory limits and eviction monitoring.
