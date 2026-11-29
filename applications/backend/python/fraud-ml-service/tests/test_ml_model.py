import csv
from pathlib import Path
import pytest
from app.ml.features import FEATURE_NAMES, extract_features
from app.ml.model import load_model, predict, train_model

BASE = Path(__file__).resolve().parents[1]

def records():
    with (BASE / "data/synthetic_fraud_training.csv").open(newline="", encoding="utf-8") as f:
        rows = list(csv.DictReader(f))
    for row in rows:
        for k in ("amount_minor", "transactions_last_hour", "transactions_last_5m", "cumulative_amount_24h_minor", "is_fraud"):
            row[k] = int(row[k])
        for k in ("new_device", "new_beneficiary", "country_changed", "ip_country_mismatch"):
            row[k] = bool(int(row[k]))
    return rows

def test_feature_extraction_is_stable_and_bounded():
    features = extract_features({"amount_minor": 1000, "transactions_last_hour": 9999, "channel": "MOBILE"})
    assert len(features) == len(FEATURE_NAMES)
    assert features[1] == 1000 and features[8] == 1

def test_invalid_feature_input_rejected():
    with pytest.raises(ValueError): extract_features({"amount_minor": 0})
    with pytest.raises(ValueError): extract_features({"amount_minor": 100, "channel": "UNKNOWN"})

def test_train_evaluate_and_predict(tmp_path):
    artifact = tmp_path / "model.joblib"
    metadata = train_model(records(), artifact)
    assert artifact.exists() and artifact.with_suffix(".json").exists()
    assert 0 <= metadata["metrics"]["roc_auc"] <= 1
    bundle = load_model(artifact)
    result = predict({"amount_minor": 900000, "transactions_last_hour": 7,
                      "transactions_last_5m": 4, "new_device": True,
                      "new_beneficiary": True, "channel": "MOBILE"}, bundle)
    assert 0 <= result["fraudProbability"] <= 1
    assert result["modelVersion"] == "fraud-logistic-v1"

def test_training_requires_both_classes(tmp_path):
    rows = records()[:40]
    for row in rows: row["is_fraud"] = 0
    with pytest.raises(ValueError): train_model(rows, tmp_path / "bad.joblib")
