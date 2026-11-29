from datetime import datetime, timezone, timedelta
from app.redis_feature_store import RedisFeatureStore

class FakeRedis:
    def __init__(self): self.values = {}; self.timelines = {}; self.events = {}
    def register_script(self, _script):
        def execute(keys, args):
            dedupe, timeline, events = keys
            if dedupe in self.values: return 0
            self.values[dedupe] = "1"
            self.timelines.setdefault(timeline, []).append((int(args[1]), args[2]))
            self.events.setdefault(events, {})[args[2]] = args[3]
            return 1
        return execute
    def zrangebyscore(self, key, _minimum, maximum):
        return [event_id for score, event_id in sorted(self.timelines.get(key, [])) if score <= int(maximum)]
    def hmget(self, key, ids): return [self.events.get(key, {}).get(event_id) for event_id in ids]

def test_redis_store_atomic_dedup_and_velocity_snapshot():
    client = FakeRedis(); store = RedisFeatureStore(client=client)
    now = datetime.now(timezone.utc)
    event = {"event_id":"evt-1", "customer_id":"cust-1", "amount_minor":1200,
             "currency":"eur", "device_id":"device-a", "beneficiary_id":"beneficiary-a",
             "country_code":"BG", "channel":"MOBILE", "occurred_at":now.isoformat()}
    assert store.ingest(event) is True
    assert store.ingest(event) is False
    snapshot = store.get_customer_features("cust-1", now + timedelta(seconds=1))
    assert snapshot["transactions_last_5m"] == 1
    assert snapshot["transactions_last_hour"] == 1
    assert snapshot["cumulative_amount_24h_minor"] == 1200
    assert snapshot["known_device_ids"] == ["device-a"]
    assert snapshot["known_beneficiary_ids"] == ["beneficiary-a"]
    assert snapshot["source"] == "redis-online-feature-store"

def test_redis_store_rejects_timezone_naive_timestamp():
    store = RedisFeatureStore(client=FakeRedis())
    event = {"event_id":"evt-2", "customer_id":"cust-1", "amount_minor":1,
             "currency":"USD", "occurred_at":"2026-11-29T10:00:00"}
    import pytest
    with pytest.raises(ValueError): store.ingest(event)
