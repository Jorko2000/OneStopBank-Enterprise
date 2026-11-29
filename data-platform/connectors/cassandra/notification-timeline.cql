-- Cassandra projection for high-volume notification history; not authoritative ledger storage.
CREATE KEYSPACE IF NOT EXISTS onestopbank WITH replication = {'class':'NetworkTopologyStrategy','datacenter1':1};
CREATE TABLE IF NOT EXISTS onestopbank.notification_timeline (
  customer_id uuid, bucket_month text, created_at timestamp, event_id uuid,
  channel text, template_id text, delivery_status text,
  PRIMARY KEY ((customer_id, bucket_month), created_at, event_id)
) WITH CLUSTERING ORDER BY (created_at DESC);
