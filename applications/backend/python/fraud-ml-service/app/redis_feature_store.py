"""Redis-backed online feature store. Requires redis-py; event insert is atomic via Lua."""
from __future__ import annotations
import json, os
from datetime import datetime, timedelta, timezone
from typing import Any

INGEST_LUA = r''' 
local seen = redis.call('SET', KEYS[1], '1', 'NX', 'EX', ARGV[1])
if not seen then return 0 end
redis.call('ZADD', KEYS[2], ARGV[2], ARGV[3])
redis.call('HSET', KEYS[3], ARGV[3], ARGV[4])
redis.call('EXPIRE', KEYS[2], ARGV[1])
redis.call('EXPIRE', KEYS[3], ARGV[1])
return 1
'''

class RedisFeatureStore:
    def __init__(self, client=None, prefix: str = "onestopbank:fraud:features"):
        if client is None:
            try:
                import redis
            except ImportError as exc:
                raise RuntimeError("redis-py is required for REDIS feature backend") from exc
            client = redis.Redis.from_url(os.getenv("REDIS_URL", "redis://:local_redis_only_change_me@redis:6379/1"), decode_responses=True, socket_timeout=2)
        self.client, self.prefix = client, prefix
        self._ingest_script = self.client.register_script(INGEST_LUA)

    def ingest(self, event: dict[str, Any]) -> bool:
        occurred = event.get("occurred_at") or datetime.now(timezone.utc).isoformat()
        parsed = datetime.fromisoformat(occurred.replace("Z", "+00:00"))
        if parsed.tzinfo is None: raise ValueError("occurred_at must include timezone")
        parsed = parsed.astimezone(timezone.utc)
        if int(event["amount_minor"]) <= 0: raise ValueError("amount_minor must be positive")
        customer = str(event["customer_id"])
        if not customer or len(customer) > 120: raise ValueError("invalid customer_id")
        event_id = str(event["event_id"])
        payload = {**event, "currency": str(event["currency"]).upper(), "occurred_at": parsed.isoformat()}
        base = f"{self.prefix}:{customer}"
        inserted = self._ingest_script(keys=[f"{self.prefix}:event:{event_id}", f"{base}:timeline", f"{base}:events"],
            args=[172800, int(parsed.timestamp() * 1000), event_id, json.dumps(payload, separators=(",", ":"))])
        return bool(inserted)

    def get_customer_features(self, customer_id: str, as_of: datetime | None = None) -> dict[str, Any]:
        now = as_of or datetime.now(timezone.utc)
        if now.tzinfo is None: raise ValueError("as_of must include timezone")
        now = now.astimezone(timezone.utc)
        base = f"{self.prefix}:{customer_id}"
        rows = self.client.zrangebyscore(f"{base}:timeline", "-inf", int(now.timestamp()*1000))
        raw = self.client.hmget(f"{base}:events", rows) if rows else []
        events = [json.loads(item) for item in raw if item]
        events.sort(key=lambda item: item["occurred_at"], reverse=True)
        hour = now - timedelta(hours=1); five = now - timedelta(minutes=5); day = now - timedelta(days=1)
        def ts(item): return datetime.fromisoformat(item["occurred_at"])
        hour_rows = [e for e in events if ts(e) >= hour]
        five_rows = [e for e in events if ts(e) >= five]
        day_rows = [e for e in events if ts(e) >= day]
        latest = ts(events[0]) if events else None
        return {"customer_id": customer_id, "transactions_last_hour": len(hour_rows),
            "transactions_last_5m": len(five_rows), "cumulative_amount_24h_minor": sum(int(e["amount_minor"]) for e in day_rows),
            "known_device_ids": sorted({e["device_id"] for e in events if e.get("device_id")}),
            "known_beneficiary_ids": sorted({e["beneficiary_id"] for e in events if e.get("beneficiary_id")}),
            "last_country_code": next((e.get("country_code") for e in events if e.get("country_code")), None),
            "last_event_at": latest.isoformat() if latest else None,
            "feature_age_seconds": max(0, int((now-latest).total_seconds())) if latest else None,
            "stale": latest is None or now-latest > timedelta(minutes=30), "source": "redis-online-feature-store"}
