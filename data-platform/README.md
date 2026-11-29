# Data platform and polyglot persistence

## System-of-record policy

PostgreSQL is the authoritative store for customer/account/ledger/transaction state. Financial amounts are integer minor units and ledger writes stay within the Java ledger service. The other databases are bounded-purpose projections and must be rebuildable from retained domain events or source APIs.

| Technology | Intended workload | Current artifact |
|---|---|---|
| PostgreSQL | transactional source of truth | active Compose service + SQL init/migrations |
| Oracle | legacy core-banking read adapter | parameterized read-only query contract |
| MongoDB | customer/profile document projection | sample upsert projection code |
| Redis | cache, rate limits, short-lived derived data | cache contract; active local Compose |
| Cassandra | partitioned notification timeline | CQL table definition |
| ClickHouse | analytical event warehouse | MergeTree schema |
| Elasticsearch | operational transaction search | index mapping |

Optional services live in `docker-compose.data-platform.yml` profiles to avoid starting every database on a developer laptop. Example: `docker compose -f docker-compose.data-platform.yml --profile analytics up -d`. Add credentials, TLS, health checks, persistence sizing, backup and retention policies before shared use.
