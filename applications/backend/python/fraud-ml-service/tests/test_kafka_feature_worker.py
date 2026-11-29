import pytest
from app.kafka_feature_worker import normalize_event

def test_normalize_kafka_event():
    event = normalize_event({"event_id":"e1", "customer_id":"c1", "amount_minor":500,
                             "currency":"eur"})
    assert event["currency"] == "EUR"
    assert event["channel"] == "API"

def test_reject_invalid_kafka_event():
    with pytest.raises(ValueError): normalize_event({"event_id":"e1"})
    with pytest.raises(ValueError): normalize_event({"event_id":"e1", "customer_id":"c1", "amount_minor":0, "currency":"EUR"})
