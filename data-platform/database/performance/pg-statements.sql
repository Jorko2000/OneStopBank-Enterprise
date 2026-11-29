-- Run as a database administrator in a controlled environment.
-- pg_stat_statements must be added to shared_preload_libraries and PostgreSQL restarted
-- before CREATE EXTENSION can expose normalized query statistics.
CREATE EXTENSION IF NOT EXISTS pg_stat_statements;

-- Top queries by cumulative execution time; inspect before changing indexes or SQL.
SELECT
  calls,
  round(total_exec_time::numeric, 2) AS total_exec_ms,
  round(mean_exec_time::numeric, 2) AS mean_exec_ms,
  rows,
  left(query, 240) AS normalized_query
FROM pg_stat_statements
ORDER BY total_exec_time DESC
LIMIT 25;

-- Cache hit ratio is a diagnostic signal, not a standalone performance target.
SELECT
  sum(blks_hit)::numeric / NULLIF(sum(blks_hit) + sum(blks_read), 0) AS shared_buffer_hit_ratio
FROM pg_stat_database;
