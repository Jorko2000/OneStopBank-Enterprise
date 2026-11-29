#!/usr/bin/env bash
set -euo pipefail
BOOTSTRAP_SERVER="${KAFKA_BOOTSTRAP_SERVER:-localhost:9092}"
PARTITIONS="${KAFKA_TOPIC_PARTITIONS:-3}"
REPLICATION_FACTOR="${KAFKA_TOPIC_REPLICATION_FACTOR:-1}"
TOPICS=(
  banking.account.events
  banking.transaction.events
  banking.payment.events
  banking.risk.events
  banking.account.events.DLQ
  banking.transaction.events.DLQ
  banking.payment.events.DLQ
  banking.risk.events.DLQ
)
for topic in "${TOPICS[@]}"; do
  docker compose exec -T kafka /opt/bitnami/kafka/bin/kafka-topics.sh \
    --bootstrap-server "$BOOTSTRAP_SERVER" --create --if-not-exists \
    --topic "$topic" --partitions "$PARTITIONS" --replication-factor "$REPLICATION_FACTOR"
done
printf 'Created or confirmed %s topics on %s\n' "${#TOPICS[@]}" "$BOOTSTRAP_SERVER"
