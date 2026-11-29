"""Explainable fraud intelligence API with a persistent SQLite demo window store.

Signals are derived from the service's own observed transaction history, not from
client-supplied counters. This is a portfolio baseline, not a trained ML model.
"""
from __future__ import annotations

import os
import json
import sqlite3
import threading
from datetime import datetime, timedelta, timezone
from contextlib import closing
from pathlib import Path
from typing import Optional

from fastapi import FastAPI, HTTPException, Request, Header
from pydantic import BaseModel, ConfigDict, Field, field_validator

app = FastAPI(title="OneStopBank Fraud Intelligence", version="0.4.0")
from . import monitoring
from time import perf_counter

@app.middleware("http")
async def observe_http_requests(request: Request, call_next):
    started = perf_counter()
    status = 500
    try:
        response = await call_next(request)
        status = response.status_code
        return response
    finally:
        route = request.scope.get("route")
        route_name = getattr(route, "path", "unmatched")
        monitoring.REQUESTS.labels(request.method, route_name, str(status)).inc()
        monitoring.LATENCY.labels(request.method, route_name).observe(perf_counter() - started)

DB_PATH = Path(os.getenv("FRAUD_DB_PATH", "/tmp/onestopbank-fraud.db"))
HIGH_VALUE_MINOR = int(os.getenv("FRAUD_HIGH_VALUE_MINOR", "1000000"))
DAILY_CUMULATIVE_MINOR = int(os.getenv("FRAUD_DAILY_CUMULATIVE_MINOR", "5000000"))
STRUCTURING_MIN_COUNT = int(os.getenv("FRAUD_STRUCTURING_MIN_COUNT", "3"))
_lock = threading.RLock()


class RiskRequest(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True, extra="forbid")
    transaction_id: str = Field(min_length=1, max_length=120)
    customer_id: str = Field(min_length=1, max_length=120)
    amount_minor: int = Field(gt=0, le=10**14)
    currency: str = Field(pattern=r"^[A-Za-z]{3}$")
    device_id: Optional[str] = Field(default=None, max_length=160)
    country_code: Optional[str] = Field(default=None, pattern=r"^[A-Za-z]{2}$")
    ip_country_code: Optional[str] = Field(default=None, pattern=r"^[A-Za-z]{2}$")
    beneficiary_id: Optional[str] = Field(default=None, max_length=160)
    channel: str = Field(default="WEB", pattern=r"^(WEB|MOBILE|BRANCH|API)$")
    occurred_at: Optional[datetime] = None

    @field_validator("occurred_at")
    @classmethod
    def normalize_timestamp(cls, value: Optional[datetime]) -> Optional[datetime]:
        if value is None:
            return None
        if value.tzinfo is None:
            raise ValueError("occurred_at must include a timezone")
        return value.astimezone(timezone.utc)


def connect() -> sqlite3.Connection:
    DB_PATH.parent.mkdir(parents=True, exist_ok=True)
    db = sqlite3.connect(DB_PATH, timeout=10, isolation_level=None)
    db.row_factory = sqlite3.Row
    db.execute("PRAGMA journal_mode=WAL")
    db.execute("""CREATE TABLE IF NOT EXISTS observed_transactions (
        transaction_id TEXT PRIMARY KEY,
        customer_id TEXT NOT NULL,
        amount_minor INTEGER NOT NULL,
        currency TEXT NOT NULL,
        device_id TEXT,
        country_code TEXT,
        occurred_at TEXT NOT NULL,
        risk_result TEXT,
        beneficiary_id TEXT,
        ip_country_code TEXT,
        channel TEXT NOT NULL DEFAULT 'WEB'
    )""")
    columns = {row["name"] for row in db.execute("PRAGMA table_info(observed_transactions)")}
    if "risk_result" not in columns:
        db.execute("ALTER TABLE observed_transactions ADD COLUMN risk_result TEXT")
    for column, declaration in (("beneficiary_id", "TEXT"), ("ip_country_code", "TEXT"), ("channel", "TEXT NOT NULL DEFAULT 'WEB'")):
        if column not in columns:
            db.execute(f"ALTER TABLE observed_transactions ADD COLUMN {column} {declaration}")
    db.execute("CREATE INDEX IF NOT EXISTS idx_observed_customer_time ON observed_transactions(customer_id, occurred_at)")
    return db


def evaluate(request: RiskRequest) -> dict:
    now = request.occurred_at or datetime.now(timezone.utc)
    now_iso = now.isoformat()
    hour_ago = (now - timedelta(hours=1)).isoformat()
    day_ago = (now - timedelta(days=1)).isoformat()
    five_minutes_ago = (now - timedelta(minutes=5)).isoformat()
    reasons: list[str] = ["baseline_rules_passed"]

    with _lock, closing(connect()) as db:
        db.execute("BEGIN IMMEDIATE")
        existing = db.execute(
            "SELECT * FROM observed_transactions WHERE transaction_id=?",
            (request.transaction_id,),
        ).fetchone()
        if existing:
            if (existing["customer_id"] != request.customer_id
                    or existing["amount_minor"] != request.amount_minor
                    or existing["currency"] != request.currency.upper()
                    or existing["beneficiary_id"] != request.beneficiary_id
                    or existing["channel"] != request.channel
                    or existing["ip_country_code"] != (request.ip_country_code.upper() if request.ip_country_code else None)) :
                db.rollback()
                raise HTTPException(status_code=409, detail="transaction_id already exists with different transaction data")
            # Return the exact original decision on retry; do not double-count the event.
            stored = existing["risk_result"]
            db.rollback()
            if stored:
                return json.loads(stored)
            raise HTTPException(status_code=409, detail="Existing event has no stored risk decision; manual reconciliation required")

        history_hour = db.execute(
            "SELECT COUNT(*) AS n FROM observed_transactions WHERE customer_id=? AND occurred_at>=? AND occurred_at<=?",
            (request.customer_id, hour_ago, now_iso),
        ).fetchone()["n"]
        history_day = db.execute(
            "SELECT COALESCE(SUM(amount_minor),0) AS total, COUNT(*) AS n FROM observed_transactions WHERE customer_id=? AND occurred_at>=? AND occurred_at<=?",
            (request.customer_id, day_ago, now_iso),
        ).fetchone()
        rapid_count = db.execute(
            "SELECT COUNT(*) AS n FROM observed_transactions WHERE customer_id=? AND occurred_at>=? AND occurred_at<=?",
            (request.customer_id, five_minutes_ago, now_iso),
        ).fetchone()["n"]
        repeated = db.execute(
            "SELECT COUNT(*) AS n FROM observed_transactions WHERE customer_id=? AND amount_minor=? AND occurred_at>=? AND occurred_at<=?",
            (request.customer_id, request.amount_minor, day_ago, now_iso),
        ).fetchone()["n"]
        known_device = False
        if request.device_id:
            known_device = db.execute(
                "SELECT 1 FROM observed_transactions WHERE customer_id=? AND device_id=? LIMIT 1",
                (request.customer_id, request.device_id),
            ).fetchone() is not None
        known_beneficiary = False
        if request.beneficiary_id:
            known_beneficiary = db.execute(
                "SELECT 1 FROM observed_transactions WHERE customer_id=? AND beneficiary_id=? LIMIT 1",
                (request.customer_id, request.beneficiary_id),
            ).fetchone() is not None
        prior_ip_country = db.execute(
            "SELECT ip_country_code FROM observed_transactions WHERE customer_id=? AND ip_country_code IS NOT NULL ORDER BY occurred_at DESC LIMIT 1",
            (request.customer_id,),
        ).fetchone()
        prior_country = db.execute(
            "SELECT country_code FROM observed_transactions WHERE customer_id=? AND country_code IS NOT NULL ORDER BY occurred_at DESC LIMIT 1",
            (request.customer_id,),
        ).fetchone()

        transaction_count_hour = int(history_hour) + 1
        daily_total = int(history_day["total"]) + request.amount_minor
        rapid_count += 1
        repeated += 1
        if request.amount_minor >= HIGH_VALUE_MINOR:
            reasons.append("large_amount_review")
        if transaction_count_hour >= 5:
            reasons.append("customer_velocity_1h")
        if rapid_count >= 3:
            reasons.append("rapid_sequence_5m")
        if daily_total >= DAILY_CUMULATIVE_MINOR:
            reasons.append("high_cumulative_value_24h")
        if repeated >= STRUCTURING_MIN_COUNT and request.amount_minor < HIGH_VALUE_MINOR:
            reasons.append("repeated_similar_amount_pattern")
        if request.device_id and not known_device:
            reasons.append("new_customer_device")
        country_changed = bool(prior_country and request.country_code and
                               prior_country["country_code"] != request.country_code.upper())
        if country_changed:
            reasons.append("country_change_from_prior_activity")
        if request.beneficiary_id and not known_beneficiary:
            reasons.append("new_beneficiary")
        ip_country_changed = bool(prior_ip_country and request.ip_country_code and
                                  prior_ip_country["ip_country_code"] != request.ip_country_code.upper())
        if ip_country_changed:
            reasons.append("ip_country_change_from_prior_activity")
        if request.country_code and request.ip_country_code and request.country_code.upper() != request.ip_country_code.upper():
            reasons.append("origin_ip_country_mismatch")

        result = _build_result(request, reasons, transaction_count_hour, daily_total, rapid_count)
        db.execute(
            "INSERT INTO observed_transactions "
            "(transaction_id,customer_id,amount_minor,currency,device_id,country_code,occurred_at,risk_result,beneficiary_id,ip_country_code,channel) "
            "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
            (request.transaction_id, request.customer_id, request.amount_minor,
             request.currency.upper(), request.device_id,
             request.country_code.upper() if request.country_code else None, now_iso,
             json.dumps(result, separators=(",", ":")), request.beneficiary_id,
             request.ip_country_code.upper() if request.ip_country_code else None, request.channel),
        )
        db.commit()

    monitoring.PREDICTIONS.labels("rules", result["decision"]).inc()
    return result


def _evaluate_from_history(request: RiskRequest, db: sqlite3.Connection,
                           now: datetime, include_current: bool) -> dict:
    # For idempotent retries, return a neutral duplicate acknowledgement.
    return {
        "transactionId": request.transaction_id, "riskScore": 0,
        "riskProbability": 0.0, "decision": "DUPLICATE_EVENT",
        "reasons": ["idempotent_duplicate"], "modelVersion": "behavioral-rules-v1",
        "policyVersion": "retail-monitoring-2026-11", "decisionSupportOnly": True,
    }


def _build_result(request: RiskRequest, reasons: list[str],
                  count_hour: int, daily_total: int, count_five_minutes: int) -> dict:
    weights = {
        "large_amount_review": 25, "customer_velocity_1h": 20,
        "rapid_sequence_5m": 20, "high_cumulative_value_24h": 25,
        "repeated_similar_amount_pattern": 30, "new_customer_device": 15,
        "country_change_from_prior_activity": 20, "new_beneficiary": 20,
        "ip_country_change_from_prior_activity": 15, "origin_ip_country_mismatch": 20,
    }
    score = min(100, 5 + sum(weights.get(reason, 0) for reason in reasons))
    decision = "APPROVE"
    if score >= 70:
        decision = "MANUAL_REVIEW"
    elif score >= 40:
        decision = "STEP_UP_AUTH"
    return {
        "transactionId": request.transaction_id,
        "riskScore": score,
        "riskProbability": round(score / 100, 2),
        "decision": decision,
        "reasons": reasons,
        "signals": {
            "customerTransactionsLastHour": count_hour,
            "customerTransactionsLastFiveMinutes": count_five_minutes,
            "customerCumulativeAmount24hMinor": daily_total,
            "beneficiaryKnown": bool(request.beneficiary_id),
            "channel": request.channel,
        },
        "modelVersion": "behavioral-rules-v1",
        "policyVersion": "retail-monitoring-2026-11",
        "decisionSupportOnly": True,
    }


@app.get("/health")
def health() -> dict[str, str]:
    return {"status": "UP", "service": "fraud-ml-service"}


@app.post("/v1/fraud/score")
def score(request: RiskRequest) -> dict:
    return evaluate(request)


@app.get("/v1/fraud/customers/{customer_id}/activity")
def customer_activity(customer_id: str) -> dict:
    with _lock, closing(connect()) as db:
        rows = db.execute(
            "SELECT COUNT(*) AS transaction_count, COALESCE(SUM(amount_minor),0) AS total_minor "
            "FROM observed_transactions WHERE customer_id=? AND occurred_at>=?",
            (customer_id, (datetime.now(timezone.utc)-timedelta(days=1)).isoformat()),
        ).fetchone()
    return {"customerId": customer_id, "transactions24h": rows["transaction_count"],
            "amountMinor24h": rows["total_minor"]}

# Experimental ML endpoint. Rules-based scoring remains the primary baseline.
class MLFeatureRequest(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True, extra="forbid")
    amount_minor: int = Field(gt=0, le=10**14)
    transactions_last_hour: int = Field(default=0, ge=0, le=100000)
    transactions_last_5m: int = Field(default=0, ge=0, le=100000)
    cumulative_amount_24h_minor: int = Field(default=0, ge=0, le=10**14)
    new_device: bool = False
    new_beneficiary: bool = False
    country_changed: bool = False
    ip_country_mismatch: bool = False
    channel: str = Field(default="WEB", pattern=r"^(WEB|MOBILE|BRANCH|API)$")


@app.post("/v1/fraud/ml-score")
def ml_score(request: MLFeatureRequest) -> dict:
    """Experimental model score; not a standalone authorization or decline decision."""
    from .ml.model import load_model, predict
    artifact = Path(os.getenv("FRAUD_MODEL_PATH", str(Path(__file__).resolve().parents[1] / "artifacts" / "fraud-model.joblib")))
    if not artifact.exists():
        raise HTTPException(status_code=503, detail="ML model is not trained; run scripts/train_model.py")
    try:
        bundle = load_model(artifact)
        result = predict(request.model_dump(), bundle)
    except (ValueError, OSError) as exc:
        raise HTTPException(status_code=503, detail=f"ML model unavailable: {exc}") from exc
    result["decisionSupportOnly"] = True
    monitoring.PREDICTIONS.labels("ml", str(result.get("decision", "SCORED"))).inc()
    result["dataNotice"] = "Experimental model trained on synthetic demonstration data; not validated for production fraud decisions."
    return result

# Phase 64: governed model lifecycle and delayed-label monitoring.
from hmac import compare_digest
from fastapi import Header
from .governance import store as governance_store
from pydantic import BaseModel, ConfigDict, Field

class GovernanceModelRegistration(BaseModel):
    model_config = ConfigDict(extra="forbid")
    version: str = Field(min_length=3, max_length=120)
    artifact_path: str = Field(min_length=1, max_length=500)
    metrics: dict = Field(default_factory=dict)

class GovernanceAction(BaseModel):
    model_config = ConfigDict(extra="forbid")
    actor: str = Field(min_length=2, max_length=160)
    reason: str = Field(min_length=8, max_length=500)

class PredictionLogRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")
    prediction_id: str = Field(min_length=1, max_length=160)
    model_version: str = Field(min_length=3, max_length=120)
    probability: float = Field(ge=0, le=1)
    predicted_label: int = Field(ge=0, le=1)

class PredictionLabelRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")
    actual_label: int = Field(ge=0, le=1)

def require_governance_key(x_governance_key: str | None = Header(default=None)):
    expected = os.getenv("FRAUD_GOVERNANCE_API_KEY")
    if not expected or not x_governance_key or not compare_digest(expected, x_governance_key):
        raise HTTPException(status_code=401, detail="valid governance API key required")

@app.get("/v1/fraud/governance/models")
def governance_models(_: None = __import__('fastapi').Depends(require_governance_key)):
    return {"models": governance_store.registry()}

@app.post("/v1/fraud/governance/models", status_code=201)
def governance_register(request: GovernanceModelRegistration, _: None = __import__('fastapi').Depends(require_governance_key)):
    try: governance_store.register_model(request.version, request.artifact_path, request.metrics)
    except sqlite3.IntegrityError as exc: raise HTTPException(status_code=409, detail="model version already registered") from exc
    return {"version":request.version,"status":"CANDIDATE"}

@app.post("/v1/fraud/governance/models/{version}/promote")
def governance_promote(version: str, request: GovernanceAction, challenger: bool = False, _: None = __import__('fastapi').Depends(require_governance_key)):
    try: governance_store.promote(version, request.actor, request.reason, 'CHALLENGER' if challenger else 'CHAMPION')
    except KeyError as exc: raise HTTPException(status_code=404, detail=str(exc)) from exc
    return {"version":version,"status":"CHALLENGER" if challenger else "CHAMPION"}

@app.post("/v1/fraud/governance/models/{version}/rollback")
def governance_rollback(version: str, request: GovernanceAction, _: None = __import__('fastapi').Depends(require_governance_key)):
    try: governance_store.rollback(version, request.actor, request.reason)
    except KeyError as exc: raise HTTPException(status_code=404, detail=str(exc)) from exc
    return {"version":version,"status":"CHAMPION"}

@app.get("/v1/fraud/governance/audit")
def governance_audit(_: None = __import__('fastapi').Depends(require_governance_key)):
    return {"events":governance_store.audit()}

@app.post("/v1/fraud/governance/predictions", status_code=201)
def governance_log_prediction(request: PredictionLogRequest, _: None = __import__('fastapi').Depends(require_governance_key)):
    try: governance_store.log_prediction(request.prediction_id,request.model_version,request.probability,request.predicted_label)
    except sqlite3.IntegrityError as exc: raise HTTPException(status_code=409,detail="prediction already logged") from exc
    return {"predictionId":request.prediction_id,"logged":True}

@app.post("/v1/fraud/governance/predictions/{prediction_id}/label")
def governance_label_prediction(prediction_id: str, request: PredictionLabelRequest, _: None = __import__('fastapi').Depends(require_governance_key)):
    try: governance_store.label_prediction(prediction_id,request.actual_label)
    except KeyError as exc: raise HTTPException(status_code=404,detail=str(exc)) from exc
    return {"predictionId":prediction_id,"labeled":True}

@app.get("/v1/fraud/governance/models/{version}/monitoring")
def governance_monitoring(version: str, _: None = __import__('fastapi').Depends(require_governance_key)):
    return governance_store.monitoring_summary(version)


# Phase 65: operational metrics and controlled population-drift diagnostics.
class DriftCheckRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")
    feature: str = Field(min_length=1, max_length=80, pattern=r"^[a-zA-Z][a-zA-Z0-9_]*$")
    reference: list[float] = Field(min_length=2, max_length=10000)
    current: list[float] = Field(min_length=2, max_length=10000)
    buckets: int = Field(default=10, ge=2, le=20)

@app.get("/metrics", include_in_schema=False)
def prometheus_metrics():
    from fastapi.responses import Response
    payload, content_type = monitoring.metrics_payload()
    return Response(content=payload, media_type=content_type)

@app.post("/v1/fraud/monitoring/drift")
def submit_drift_check(request: DriftCheckRequest, _: None = __import__('fastapi').Depends(require_governance_key)):
    try:
        psi = monitoring.population_stability_index(request.reference, request.current, request.buckets)
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    monitoring.DRIFT_PSI.labels(request.feature).set(psi)
    band = "LOW" if psi < 0.1 else "MODERATE" if psi < 0.2 else "HIGH"
    return {"feature": request.feature, "psi": psi, "band": band, "observations": {"reference": len(request.reference), "current": len(request.current)}, "note": "PSI is a screening signal; thresholds require feature-specific validation."}

# Phase 66: governed online inference and shadow challenger evaluation.
from uuid import uuid4
from time import perf_counter
from .ml import serving
from .ml.features import FEATURE_NAMES
from prometheus_client import generate_latest

class ModelServingRequest(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True, extra="forbid")
    amount_minor: int = Field(gt=0, le=10**14)
    transactions_last_hour: int = Field(default=0, ge=0, le=100000)
    transactions_last_5m: int = Field(default=0, ge=0, le=100000)
    cumulative_amount_24h_minor: int = Field(default=0, ge=0, le=10**14)
    new_device: bool = False
    new_beneficiary: bool = False
    country_changed: bool = False
    ip_country_mismatch: bool = False
    channel: str = Field(default="WEB", pattern=r"^(WEB|MOBILE|BRANCH|API)$")

def _governed_models():
    rows = governance_store.registry()
    champion = next((r for r in rows if r["status"] == "CHAMPION"), None)
    challenger = next((r for r in rows if r["status"] == "CHALLENGER"), None)
    return champion, challenger

def _safe_model_score(row: dict, record: dict) -> dict:
    return serving.score(row["version"], row["artifactPath"], record)

@app.get("/v1/fraud/serving/health")
def model_serving_health():
    champion, challenger = _governed_models()
    return {"status": "READY" if champion else "NO_CHAMPION", "championVersion": champion["version"] if champion else None,
            "challengerVersion": challenger["version"] if challenger else None,
            "cacheEntries": len(serving._cache), "decisionSupportOnly": True}

@app.post("/v1/fraud/serving/score")
def governed_model_score(request: ModelServingRequest):
    champion, _ = _governed_models()
    if not champion:
        raise HTTPException(status_code=503, detail="no governed champion model is registered")
    record = request.model_dump()
    started = perf_counter()
    try:
        result = _safe_model_score(champion, record)
    except (ValueError, OSError, KeyError) as exc:
        monitoring.SERVING_REQUESTS.labels(champion["version"], "champion", "error").inc()
        raise HTTPException(status_code=503, detail=f"champion model unavailable: {exc}") from exc
    finally:
        monitoring.SERVING_LATENCY.labels(champion["version"], "champion").observe(perf_counter() - started)
    monitoring.SERVING_REQUESTS.labels(champion["version"], "champion", "success").inc()
    monitoring.SERVING_CACHE.set(len(serving._cache))
    prediction_id = str(uuid4())
    try:
        governance_store.log_prediction(prediction_id, champion["version"], result["fraudProbability"], int(result["fraudProbability"] >= result["threshold"]))
    except sqlite3.Error as exc:
        # Inference succeeds only if its audit/monitoring record can be persisted.
        raise HTTPException(status_code=503, detail="prediction log persistence failed") from exc
    challenger_result = None
    _, challenger = _governed_models()
    if challenger:
        challenger_started = perf_counter()
        try:
            challenger_result = _safe_model_score(challenger, record)
            monitoring.SERVING_REQUESTS.labels(challenger["version"], "challenger", "success").inc()
        except (ValueError, OSError, KeyError):
            monitoring.SERVING_REQUESTS.labels(challenger["version"], "challenger", "error").inc()
        finally:
            monitoring.SERVING_LATENCY.labels(challenger["version"], "challenger").observe(perf_counter() - challenger_started)
    return {"predictionId": prediction_id, "champion": result, "challengerShadow": challenger_result,
            "challengerAffectsDecision": False, "decisionSupportOnly": True,
            "dataNotice": "Experimental model trained on synthetic demonstration data; human review and independent validation are required."}

# Phase 67: event-driven online feature store (SQLite reference adapter).
from .feature_store import FeatureStore
from datetime import timezone as _timezone
if os.getenv("FRAUD_FEATURE_BACKEND", "sqlite").lower() == "redis":
    from .redis_feature_store import RedisFeatureStore
    feature_store = RedisFeatureStore()
else:
    feature_store = FeatureStore()

class FeatureEventRequest(BaseModel):
    model_config = ConfigDict(str_strip_whitespace=True, extra="forbid")
    event_id: str = Field(min_length=1, max_length=160)
    customer_id: str = Field(min_length=1, max_length=120)
    amount_minor: int = Field(gt=0, le=10**14)
    currency: str = Field(pattern=r"^[A-Za-z]{3}$")
    device_id: Optional[str] = Field(default=None, max_length=160)
    beneficiary_id: Optional[str] = Field(default=None, max_length=160)
    country_code: Optional[str] = Field(default=None, pattern=r"^[A-Za-z]{2}$")
    channel: str = Field(default="WEB", pattern=r"^(WEB|MOBILE|BRANCH|API)$")
    occurred_at: Optional[datetime] = None

    @field_validator("occurred_at")
    @classmethod
    def feature_event_timestamp_timezone(cls, value):
        if value is not None and value.tzinfo is None:
            raise ValueError("occurred_at must include a timezone")
        return value.astimezone(_timezone.utc) if value else None

@app.post("/v1/fraud/features/events", status_code=202)
def ingest_feature_event(request: FeatureEventRequest):
    try:
        inserted = feature_store.ingest(request.model_dump(mode="json"))
    except ValueError as exc:
        raise HTTPException(status_code=422, detail=str(exc)) from exc
    except Exception as exc:
        raise HTTPException(status_code=503, detail="feature store unavailable") from exc
    return {"accepted": True, "duplicate": not inserted, "eventId": request.event_id}

@app.get("/v1/fraud/features/customers/{customer_id}")
def get_customer_feature_snapshot(customer_id: str):
    if not customer_id.strip() or len(customer_id) > 120:
        raise HTTPException(status_code=422, detail="invalid customer_id")
    try:
        return feature_store.get_customer_features(customer_id)
    except Exception as exc:
        raise HTTPException(status_code=503, detail="feature store unavailable") from exc
