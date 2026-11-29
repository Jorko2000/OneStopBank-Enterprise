"""SQLite reference online feature store with idempotent event ingestion.

A Redis-compatible interface can replace this adapter in distributed deployments.
"""
from __future__ import annotations
import os, sqlite3
from datetime import datetime, timedelta, timezone
from pathlib import Path
from typing import Any

class FeatureStore:
    def __init__(self, path: str | None = None):
        self.path = path or os.getenv("FRAUD_FEATURE_DB_PATH", "/tmp/onestopbank-features.db")

    def _connect(self):
        Path(self.path).parent.mkdir(parents=True, exist_ok=True)
        db = sqlite3.connect(self.path, timeout=10)
        db.row_factory = sqlite3.Row
        db.execute("PRAGMA journal_mode=WAL")
        db.executescript("""
        CREATE TABLE IF NOT EXISTS feature_events (
          event_id TEXT PRIMARY KEY, customer_id TEXT NOT NULL, amount_minor INTEGER NOT NULL CHECK(amount_minor > 0),
          currency TEXT NOT NULL, device_id TEXT, beneficiary_id TEXT, country_code TEXT,
          channel TEXT NOT NULL, occurred_at TEXT NOT NULL
        );
        CREATE INDEX IF NOT EXISTS idx_feature_customer_time ON feature_events(customer_id, occurred_at);
        CREATE INDEX IF NOT EXISTS idx_feature_beneficiary ON feature_events(customer_id, beneficiary_id);
        CREATE INDEX IF NOT EXISTS idx_feature_device ON feature_events(customer_id, device_id);
        """)
        return db

    def ingest(self, event: dict[str, Any]) -> bool:
        occurred = event.get("occurred_at") or datetime.now(timezone.utc).isoformat()
        parsed = datetime.fromisoformat(occurred.replace("Z", "+00:00"))
        if parsed.tzinfo is None: raise ValueError("occurred_at must include timezone")
        occurred = parsed.astimezone(timezone.utc).isoformat()
        with self._connect() as db:
            cur = db.execute("INSERT OR IGNORE INTO feature_events(event_id,customer_id,amount_minor,currency,device_id,beneficiary_id,country_code,channel,occurred_at) VALUES(?,?,?,?,?,?,?,?,?)",
                (event["event_id"], event["customer_id"], event["amount_minor"], event["currency"].upper(), event.get("device_id"), event.get("beneficiary_id"), event.get("country_code"), event.get("channel", "WEB"), occurred))
            return cur.rowcount == 1

    def get_customer_features(self, customer_id: str, as_of: datetime | None = None) -> dict[str, Any]:
        now = as_of or datetime.now(timezone.utc)
        if now.tzinfo is None: raise ValueError("as_of must include timezone")
        now = now.astimezone(timezone.utc)
        with self._connect() as db:
            rows = db.execute("SELECT * FROM feature_events WHERE customer_id=? AND occurred_at<=? ORDER BY occurred_at DESC", (customer_id, now.isoformat())).fetchall()
        hour = now - timedelta(hours=1); five = now - timedelta(minutes=5); day = now - timedelta(days=1)
        recent = [(r, datetime.fromisoformat(r["occurred_at"])) for r in rows]
        hour_rows = [r for r,t in recent if t >= hour]
        five_rows = [r for r,t in recent if t >= five]
        day_rows = [r for r,t in recent if t >= day]
        latest = recent[0][1] if recent else None
        return {
          "customer_id": customer_id,
          "transactions_last_hour": len(hour_rows),
          "transactions_last_5m": len(five_rows),
          "cumulative_amount_24h_minor": sum(r["amount_minor"] for r in day_rows),
          "known_device_ids": sorted({r["device_id"] for r,t in recent if r["device_id"]}),
          "known_beneficiary_ids": sorted({r["beneficiary_id"] for r,t in recent if r["beneficiary_id"]}),
          "last_country_code": next((r["country_code"] for r,t in recent if r["country_code"]), None),
          "last_event_at": latest.isoformat() if latest else None,
          "feature_age_seconds": max(0, int((now-latest).total_seconds())) if latest else None,
          "stale": latest is None or now-latest > timedelta(minutes=30),
          "source": "sqlite-reference-feature-store"
        }
