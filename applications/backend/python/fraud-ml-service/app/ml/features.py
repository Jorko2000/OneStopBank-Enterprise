"""Stable, bounded feature extraction shared by training and inference."""
from __future__ import annotations

FEATURE_NAMES = (
    "log_amount_minor", "transactions_last_hour", "transactions_last_5m",
    "cumulative_amount_24h_minor", "new_device", "new_beneficiary",
    "country_changed", "ip_country_mismatch", "channel_mobile", "channel_api",
)


def extract_features(record: dict) -> list[float]:
    amount = int(record.get("amount_minor", 0))
    if amount <= 0:
        raise ValueError("amount_minor must be positive")
    channel = str(record.get("channel", "WEB")).upper()
    if channel not in {"WEB", "MOBILE", "BRANCH", "API"}:
        raise ValueError("unsupported channel")
    import math
    return [
        math.log1p(amount),
        float(max(0, min(int(record.get("transactions_last_hour", 0)), 1000))),
        float(max(0, min(int(record.get("transactions_last_5m", 0)), 1000))),
        math.log1p(max(0, int(record.get("cumulative_amount_24h_minor", 0)))),
        float(bool(record.get("new_device", False))),
        float(bool(record.get("new_beneficiary", False))),
        float(bool(record.get("country_changed", False))),
        float(bool(record.get("ip_country_mismatch", False))),
        float(channel == "MOBILE"),
        float(channel == "API"),
    ]
