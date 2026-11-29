"""Model comparison, transparent feature attribution and population drift utilities."""
from __future__ import annotations
from pathlib import Path
import json
import joblib
import numpy as np
from sklearn.ensemble import RandomForestClassifier, GradientBoostingClassifier
from sklearn.metrics import average_precision_score, f1_score, precision_score, recall_score, roc_auc_score
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import StandardScaler
from .features import FEATURE_NAMES, extract_features


def compare_models(records: list[dict], output_dir: str | Path, random_state: int = 42) -> dict:
    if len(records) < 40:
        raise ValueError("at least 40 labeled records are required")
    y = np.asarray([int(r["is_fraud"]) for r in records])
    if set(y.tolist()) != {0, 1} or min(np.bincount(y)) < 5:
        raise ValueError("both classes with at least five records are required")
    x = np.asarray([extract_features(r) for r in records])
    xt, xv, yt, yv = train_test_split(x, y, test_size=.25, random_state=random_state, stratify=y)
    candidates = {
        "logistic_regression": Pipeline([("scale", StandardScaler()), ("model", __import__("sklearn.linear_model", fromlist=["LogisticRegression"]).LogisticRegression(max_iter=1000, class_weight="balanced", random_state=random_state))]),
        "random_forest": RandomForestClassifier(n_estimators=160, max_depth=7, min_samples_leaf=3, class_weight="balanced_subsample", random_state=random_state, n_jobs=1),
        "gradient_boosting": GradientBoostingClassifier(n_estimators=100, learning_rate=.05, max_depth=2, random_state=random_state),
    }
    out = Path(output_dir); out.mkdir(parents=True, exist_ok=True)
    results = {}
    for name, model in candidates.items():
        model.fit(xt, yt); p = model.predict_proba(xv)[:, 1]; pred = (p >= .5).astype(int)
        results[name] = {"precision": round(float(precision_score(yv,pred,zero_division=0)),4), "recall": round(float(recall_score(yv,pred,zero_division=0)),4), "f1": round(float(f1_score(yv,pred,zero_division=0)),4), "roc_auc": round(float(roc_auc_score(yv,p)),4), "average_precision": round(float(average_precision_score(yv,p)),4)}
        joblib.dump({"pipeline":model,"feature_names":FEATURE_NAMES,"model_version":f"fraud-{name}-v1"},out/f"{name}.joblib")
    winner = max(results, key=lambda n:(results[n]["average_precision"],results[n]["roc_auc"],n))
    manifest = {"registry_version":1,"selection_metric":"average_precision","selected_model":winner,"models":results,"feature_names":list(FEATURE_NAMES),"warning":"Offline comparison only. Synthetic data metrics are not evidence of production performance."}
    (out/"model-registry.json").write_text(json.dumps(manifest,indent=2),encoding="utf-8")
    return manifest


def explain_prediction(record: dict, bundle: dict) -> dict:
    """Return transparent model-specific feature contributions, not SHAP values."""
    model = bundle["pipeline"]
    features = np.asarray(extract_features(record),dtype=float)
    estimator = model.named_steps.get("model", model.named_steps.get("classifier")) if hasattr(model,"named_steps") else model
    names = list(bundle["feature_names"])
    if hasattr(estimator,"feature_importances_"):
        weights = np.asarray(estimator.feature_importances_,dtype=float)
        method = "global_tree_feature_importance"
        contributions = weights * np.abs(features)
    elif hasattr(estimator,"coef_"):
        coef = np.asarray(estimator.coef_[0],dtype=float)
        contributions = np.abs(coef * features)
        method = "absolute_linear_contribution_proxy"
    else:
        raise ValueError("model does not expose supported feature importance")
    total = float(contributions.sum())
    ranked = sorted(((names[i],float(contributions[i]/total) if total else 0.0) for i in range(len(names))),key=lambda x:x[1],reverse=True)
    return {"method":method,"is_shap":False,"explanations":[{"feature":k,"relativeContribution":round(v,6)} for k,v in ranked]}


def population_stability_index(reference: list[float], current: list[float], buckets: int = 10) -> float:
    """PSI with reference-derived quantile bins and epsilon smoothing."""
    if len(reference)<2 or len(current)<2 or buckets<2: raise ValueError("need at least two values per population and two buckets")
    ref=np.asarray(reference,dtype=float); cur=np.asarray(current,dtype=float)
    if not np.isfinite(ref).all() or not np.isfinite(cur).all(): raise ValueError("PSI inputs must be finite")
    edges=np.unique(np.quantile(ref,np.linspace(0,1,buckets+1)))
    if len(edges)<2: return 0.0 if np.allclose(ref.mean(),cur.mean()) else float("inf")
    edges[0]=-np.inf; edges[-1]=np.inf
    a=np.histogram(ref,bins=edges)[0].astype(float); b=np.histogram(cur,bins=edges)[0].astype(float)
    a/=len(ref); b/=len(cur); eps=1e-6; a=np.clip(a,eps,None); b=np.clip(b,eps,None)
    return float(np.sum((b-a)*np.log(b/a)))
