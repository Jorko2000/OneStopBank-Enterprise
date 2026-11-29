from datetime import datetime, timedelta, timezone

import pytest

from app import main


@pytest.fixture(autouse=True)
def isolated_database(tmp_path, monkeypatch):
    monkeypatch.setattr(main, "DB_PATH", tmp_path / "fraud-test.db")


def request(tx, customer="customer-1", amount=100_000, device="device-a",
            country="BG", at=None):
    return main.RiskRequest(
        transaction_id=tx,
        customer_id=customer,
        amount_minor=amount,
        currency="EUR",
        device_id=device,
        country_code=country,
        occurred_at=at or datetime.now(timezone.utc),
    )


def test_velocity_and_rapid_sequence_are_detected():
    base = datetime.now(timezone.utc)
    main.evaluate(request("tx-1", at=base - timedelta(minutes=3)))
    main.evaluate(request("tx-2", at=base - timedelta(minutes=2)))
    result = main.evaluate(request("tx-3", at=base))
    assert "rapid_sequence_5m" in result["reasons"]
    assert result["signals"]["customerTransactionsLastFiveMinutes"] == 3


def test_daily_cumulative_threshold_is_detected():
    base = datetime.now(timezone.utc)
    main.evaluate(request("tx-1", amount=3_000_000, at=base - timedelta(minutes=2)))
    result = main.evaluate(request("tx-2", amount=2_500_000, at=base))
    assert "high_cumulative_value_24h" in result["reasons"]


def test_repeated_similar_amounts_flag_pattern_not_legal_conclusion():
    base = datetime.now(timezone.utc)
    main.evaluate(request("tx-1", amount=200_000, at=base - timedelta(minutes=2)))
    main.evaluate(request("tx-2", amount=200_000, at=base - timedelta(minutes=1)))
    result = main.evaluate(request("tx-3", amount=200_000, at=base))
    assert "repeated_similar_amount_pattern" in result["reasons"]


def test_country_change_and_new_device_are_detected():
    base = datetime.now(timezone.utc)
    main.evaluate(request("tx-1", device="known-device", country="BG", at=base-timedelta(minutes=1)))
    result = main.evaluate(request("tx-2", device="new-device", country="DE", at=base))
    assert "new_customer_device" in result["reasons"]
    assert "country_change_from_prior_activity" in result["reasons"]


def test_duplicate_event_does_not_double_count():
    event = request("tx-1")
    first = main.evaluate(event)
    second = main.evaluate(event)
    assert first["transactionId"] == second["transactionId"]
    assert second == first


def test_transaction_id_reuse_with_different_payload_is_rejected():
    main.evaluate(request("tx-1", amount=100_000))
    with pytest.raises(Exception) as exc:
        main.evaluate(request("tx-1", amount=200_000))
    assert getattr(exc.value, "status_code", None) == 409


def test_new_beneficiary_and_ip_country_mismatch_are_explained():
    base = datetime.now(timezone.utc)
    first = main.RiskRequest(
        transaction_id="tx-base", customer_id="customer-1", amount_minor=50_000,
        currency="EUR", beneficiary_id="beneficiary-old", country_code="BG",
        ip_country_code="BG", occurred_at=base - timedelta(minutes=1),
    )
    main.evaluate(first)
    current = main.RiskRequest(
        transaction_id="tx-new-beneficiary", customer_id="customer-1", amount_minor=50_000,
        currency="EUR", beneficiary_id="beneficiary-new", country_code="BG",
        ip_country_code="DE", channel="MOBILE", occurred_at=base,
    )
    result = main.evaluate(current)
    assert "new_beneficiary" in result["reasons"]
    assert "ip_country_change_from_prior_activity" in result["reasons"]
    assert "origin_ip_country_mismatch" in result["reasons"]
    assert result["signals"]["channel"] == "MOBILE"


def test_duplicate_id_with_changed_beneficiary_is_conflict():
    event = main.RiskRequest(
        transaction_id="tx-beneficiary", customer_id="customer-1", amount_minor=100_000,
        currency="EUR", beneficiary_id="beneficiary-a",
    )
    main.evaluate(event)
    changed = event.model_copy(update={"beneficiary_id": "beneficiary-b"})
    with pytest.raises(Exception) as exc:
        main.evaluate(changed)
    assert getattr(exc.value, "status_code", None) == 409


def test_channel_is_validated():
    with pytest.raises(Exception):
        main.RiskRequest(transaction_id="tx", customer_id="c", amount_minor=1,
                         currency="EUR", channel="UNKNOWN")
