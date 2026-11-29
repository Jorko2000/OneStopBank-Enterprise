"""Model training, evaluation and inference. Metrics are meaningful only for labeled data."""
from __future__ import annotations
import json
from pathlib import Path
from typing import Iterable
import joblib
import numpy as np
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import (accuracy_score, average_precision_score, confusion_matrix,
                             f1_score, precision_score, recall_score, roc_auc_score)
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import StandardScaler
from .features import FEATURE_NAMES, extract_features

MODEL_VERSION = "fraud-logistic-v1"


def train_model(records: Iterable[dict], artifact_path: str | Path, random_state: int = 42) -> dict:
    rows = list(records)
    if len(rows) < 30:
        raise ValueError("at least 30 labeled examples are required")
    labels = np.asarray([int(row["is_fraud"]) for row in rows], dtype=int)
    if set(labels.tolist()) != {0, 1}:
        raise ValueError("training data must contain both fraud and legitimate labels")
    if min(np.bincount(labels)) < 5:
        raise ValueError("at least five examples per class are required")
    x = np.asarray([extract_features(row) for row in rows], dtype=float)
    x_train, x_test, y_train, y_test = train_test_split(
        x, labels, test_size=0.25, random_state=random_state, stratify=labels)
    pipeline = Pipeline([("scale", StandardScaler()),
                         ("classifier", LogisticRegression(max_iter=1000, class_weight="balanced", random_state=random_state))])
    pipeline.fit(x_train, y_train)
    probabilities = pipeline.predict_proba(x_test)[:, 1]
    predictions = (probabilities >= 0.5).astype(int)
    metrics = {
        "accuracy": round(float(accuracy_score(y_test, predictions)), 4),
        "precision": round(float(precision_score(y_test, predictions, zero_division=0)), 4),
        "recall": round(float(recall_score(y_test, predictions, zero_division=0)), 4),
        "f1": round(float(f1_score(y_test, predictions, zero_division=0)), 4),
        "roc_auc": round(float(roc_auc_score(y_test, probabilities)), 4),
        "average_precision": round(float(average_precision_score(y_test, probabilities)), 4),
        "confusion_matrix": confusion_matrix(y_test, predictions, labels=[0, 1]).tolist(),
        "test_examples": int(len(y_test)),
    }
    artifact = Path(artifact_path)
    artifact.parent.mkdir(parents=True, exist_ok=True)
    joblib.dump({"pipeline": pipeline, "feature_names": FEATURE_NAMES, "model_version": MODEL_VERSION}, artifact)
    metadata = {"model_version": MODEL_VERSION, "algorithm": "StandardScaler + LogisticRegression",
                "training_examples": len(rows), "fraud_examples": int(labels.sum()),
                "legitimate_examples": int(len(labels)-labels.sum()), "metrics": metrics,
                "threshold": 0.5, "data_notice": "Metrics are from the supplied labeled dataset; synthetic demo data is not evidence of real-world performance."}
    artifact.with_suffix(".json").write_text(json.dumps(metadata, indent=2), encoding="utf-8")
    return metadata


def load_model(path: str | Path):
    bundle = joblib.load(path)
    if bundle.get("feature_names") != FEATURE_NAMES:
        raise ValueError("model feature schema does not match current inference schema")
    return bundle


def predict(record: dict, bundle: dict) -> dict:
    features = np.asarray([extract_features(record)], dtype=float)
    probability = float(bundle["pipeline"].predict_proba(features)[0, 1])
    return {"modelVersion": bundle["model_version"], "fraudProbability": round(probability, 6),
            "riskScore": round(probability * 100, 2), "threshold": 0.5,
            "modelDecision": "REVIEW" if probability >= 0.5 else "LOW_RISK",
            "featureNames": list(FEATURE_NAMES)}
