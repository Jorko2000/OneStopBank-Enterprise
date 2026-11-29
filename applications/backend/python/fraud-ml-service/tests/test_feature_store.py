from datetime import datetime, timezone, timedelta
from app.feature_store import FeatureStore

def test_ingestion_is_idempotent_and_aggregates_velocity(tmp_path):
    store=FeatureStore(str(tmp_path/"features.db"))
    now=datetime(2026,1,1,12,tzinfo=timezone.utc)
    event={"event_id":"e1","customer_id":"c1","amount_minor":1200,"currency":"eur","device_id":"d1","beneficiary_id":"b1","country_code":"BG","channel":"MOBILE","occurred_at":now.isoformat()}
    assert store.ingest(event) is True
    assert store.ingest(event) is False
    store.ingest({**event,"event_id":"e2","amount_minor":800,"occurred_at":(now-timedelta(minutes=2)).isoformat(),"beneficiary_id":"b2"})
    result=store.get_customer_features("c1", now+timedelta(seconds=10))
    assert result["transactions_last_hour"]==2
    assert result["transactions_last_5m"]==2
    assert result["cumulative_amount_24h_minor"]==2000
    assert result["known_device_ids"]==["d1"]
    assert set(result["known_beneficiary_ids"])=={"b1","b2"}
    assert result["last_country_code"]=="BG"

def test_stale_and_missing_customer_features(tmp_path):
    store=FeatureStore(str(tmp_path/"features.db"))
    now=datetime(2026,1,1,tzinfo=timezone.utc)
    assert store.get_customer_features("missing",now)["stale"] is True
    store.ingest({"event_id":"e","customer_id":"c","amount_minor":10,"currency":"USD","occurred_at":now.isoformat()})
    assert store.get_customer_features("c",now+timedelta(hours=1))["stale"] is True

def test_rejects_naive_timestamp(tmp_path):
    store=FeatureStore(str(tmp_path/"features.db"))
    event={"event_id":"e","customer_id":"c","amount_minor":1,"currency":"USD","occurred_at":"2026-01-01T00:00:00"}
    try: store.ingest(event)
    except ValueError as exc: assert "timezone" in str(exc)
    else: raise AssertionError("naive timestamp should be rejected")
