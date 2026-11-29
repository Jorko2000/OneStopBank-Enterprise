# Cassandra event timeline projection

Use the DataStax Java driver / Spring Data Cassandra for high-write customer notification and device-event timelines. Model tables around query patterns (partition by customer and month, cluster by event time); avoid unbounded partitions and secondary-index scans. Use idempotent event handlers and TTL only for explicitly time-bounded projections. PostgreSQL remains the source of truth.
