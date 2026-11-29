# Phase 63 — Advanced fraud model evaluation

Adds an offline comparison of Logistic Regression, Random Forest and Gradient Boosting using a stratified holdout split. The registry manifest records per-model precision, recall, F1, ROC-AUC and average precision; selection is deterministic by average precision, then ROC-AUC, then model name. The selected model is not automatically deployed or activated.

`explain_prediction` provides ranked model-specific contribution proxies using tree feature importance or absolute linear coefficient-times-feature values. These are explicitly **not SHAP values** and should not be presented as causal explanations.

`population_stability_index` computes PSI using reference-population quantile buckets and epsilon smoothing. PSI is a monitoring signal, not proof of model degradation; investigate sample size, missingness, seasonality and label delay before action.

Run `python scripts/compare_models.py` from this directory. Artifacts are written to `artifacts/registry/`. Current data is synthetic; holdout metrics are demonstration-only. No live model registry server, approval workflow, champion/challenger traffic split or automated retraining is included.
