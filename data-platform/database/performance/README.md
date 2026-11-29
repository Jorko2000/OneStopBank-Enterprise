# PostgreSQL performance workflow

1. Enable `pg_stat_statements` through `shared_preload_libraries` in the PostgreSQL deployment, restart PostgreSQL, then run `pg-statements.sql`.
2. Capture a representative baseline before changing SQL, indexes, connection pools, or memory settings.
3. For each candidate query, capture `EXPLAIN (ANALYZE, BUFFERS, WAL, SETTINGS)` in a non-production environment with representative data.
4. Prefer evidence-driven, narrow indexes. Validate write amplification, index size, vacuum behavior, and query plans after each change.
5. Do not apply speculative indexes: the current project schema contains multiple service-owned databases and this phase deliberately avoids assuming table/column names that may not exist in every deployment profile.
6. Use connection pooling (for example PgBouncer) only after measuring connection churn and sizing pool limits against PostgreSQL `max_connections` and service concurrency.

## Safe baseline checklist

- Record PostgreSQL version, CPU/memory, storage class, dataset size, and active connection count.
- Capture p50/p95/p99 latency, throughput, error rate, lock waits, deadlocks, and replication lag where applicable.
- Compare warm-cache and cold-cache runs separately.
- Run migrations and index changes in staging first; use `CREATE INDEX CONCURRENTLY` where supported and operationally appropriate.
- Never run `EXPLAIN ANALYZE` on mutating statements in production without understanding that it executes the statement.
