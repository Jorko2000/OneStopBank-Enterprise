"""Kafka-to-Redis feature updater with manual offset commits after durable ingestion."""
from __future__ import annotations
import json, logging, os, signal, time
from .redis_feature_store import RedisFeatureStore

logging.basicConfig(level=os.getenv("LOG_LEVEL", "INFO"))
log = logging.getLogger("fraud-feature-worker")
REQUIRED = {"event_id", "customer_id", "amount_minor", "currency"}

def normalize_event(payload: dict) -> dict:
    missing = REQUIRED - payload.keys()
    if missing: raise ValueError(f"missing required fields: {','.join(sorted(missing))}")
    if not isinstance(payload["amount_minor"], int) or isinstance(payload["amount_minor"], bool) or payload["amount_minor"] <= 0:
        raise ValueError("amount_minor must be a positive integer")
    if len(str(payload["currency"])) != 3: raise ValueError("currency must be a three-letter code")
    payload = dict(payload)
    payload["currency"] = payload["currency"].upper()
    payload.setdefault("channel", "API")
    return payload

def run() -> None:
    try:
        from confluent_kafka import Consumer, KafkaError
    except ImportError as exc:
        raise RuntimeError("confluent-kafka is required to run the feature worker") from exc
    store = RedisFeatureStore()
    consumer = Consumer({"bootstrap.servers": os.getenv("KAFKA_BROKERS", "kafka:29092"),
        "group.id": os.getenv("FRAUD_FEATURE_GROUP_ID", "onestopbank-fraud-features"),
        "enable.auto.commit": False, "auto.offset.reset": "earliest"})
    topic = os.getenv("FRAUD_FEATURE_TOPIC", "banking.transaction.events")
    stopping = False
    def stop(*_):
        nonlocal stopping
        stopping = True
    signal.signal(signal.SIGTERM, stop); signal.signal(signal.SIGINT, stop)
    consumer.subscribe([topic])
    try:
        while not stopping:
            msg = consumer.poll(1.0)
            if msg is None: continue
            if msg.error():
                if msg.error().code() == KafkaError._PARTITION_EOF: continue
                raise RuntimeError(str(msg.error()))
            try:
                payload = normalize_event(json.loads(msg.value().decode("utf-8")))
                store.ingest(payload)
                consumer.commit(message=msg, asynchronous=False)
            except Exception:
                log.exception("feature event failed; offset will remain uncommitted")
                time.sleep(1)
    finally:
        consumer.close()

if __name__ == "__main__": run()
