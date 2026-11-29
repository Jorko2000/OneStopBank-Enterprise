CREATE DATABASE IF NOT EXISTS onestopbank_analytics;
CREATE TABLE IF NOT EXISTS onestopbank_analytics.transaction_events (
  event_id UUID, transaction_id UUID, customer_id UUID, event_type LowCardinality(String),
  amount_minor Int64, currency FixedString(3), occurred_at DateTime64(3, 'UTC'),
  source_country LowCardinality(String), destination_country LowCardinality(String)
) ENGINE = MergeTree PARTITION BY toYYYYMM(occurred_at)
ORDER BY (customer_id, occurred_at, transaction_id);
