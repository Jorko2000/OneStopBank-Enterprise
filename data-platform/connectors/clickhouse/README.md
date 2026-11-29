# ClickHouse analytics warehouse

Ingest sanitized Kafka topics via ClickHouse Kafka engine or a managed ingestion job into MergeTree tables. Partition by event month and order by tenant/customer/time according to approved access patterns. Use materialized views for daily transfer volume, payment success rate and fraud-score distributions. Apply row policies and pseudonymization; never query it for live balance decisions.
