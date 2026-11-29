# Experimental fraud ML workflow

Install dependencies with `pip install -r requirements.txt`.

```bash
python scripts/generate_demo_dataset.py
python scripts/train_model.py
pytest -q
```

The training command writes `artifacts/fraud-model.joblib` and a JSON metrics sidecar. The FastAPI endpoint `POST /v1/fraud/ml-score` uses `FRAUD_MODEL_PATH` if configured, otherwise the default artifact path. It returns an experimental probability and score, not an authorization decision.

For real training, provide a CSV with the feature columns in `data/synthetic_fraud_training.csv` plus a trusted `is_fraud` label (0/1), and pass `--data`. Do not train on the synthetic demo set and present its metrics as real-world performance. See `ML_MODEL_CARD.md`.

## Phase 63 — Advanced evaluation and drift
See `README_ADVANCED_ML.md`. Compare Logistic Regression, Random Forest and Gradient Boosting with a stratified holdout, create a local registry manifest, generate explicitly non-SHAP feature-contribution proxies, and calculate population stability index (PSI).
