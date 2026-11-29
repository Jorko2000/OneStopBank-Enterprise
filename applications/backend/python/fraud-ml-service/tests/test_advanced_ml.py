import csv
from pathlib import Path
import pytest
from app.ml.advanced import compare_models, explain_prediction, population_stability_index
from app.ml.model import load_model
BASE=Path(__file__).resolve().parents[1]
def rows():
    with (BASE/'data/synthetic_fraud_training.csv').open(newline='',encoding='utf-8') as f: data=list(csv.DictReader(f))
    for r in data:
        for k in ('amount_minor','transactions_last_hour','transactions_last_5m','cumulative_amount_24h_minor','is_fraud'): r[k]=int(r[k])
        for k in ('new_device','new_beneficiary','country_changed','ip_country_mismatch'): r[k]=bool(int(r[k]))
    return data

def test_compare_models_registers_three_candidates(tmp_path):
    result=compare_models(rows(),tmp_path)
    assert set(result['models'])=={'logistic_regression','random_forest','gradient_boosting'}
    assert (tmp_path/'model-registry.json').exists()
    assert (tmp_path/f"{result['selected_model']}.joblib").exists()

def test_model_explanation_is_ranked_and_disclaims_shap():
    bundle=load_model(BASE/'artifacts/fraud-model.joblib')
    result=explain_prediction({'amount_minor':500000,'new_device':True,'channel':'MOBILE'},bundle)
    assert result['is_shap'] is False
    assert result['explanations'][0]['relativeContribution'] >= result['explanations'][-1]['relativeContribution']

def test_psi_zero_for_same_population_and_positive_for_shift():
    reference=list(range(100)); assert population_stability_index(reference,reference)==pytest.approx(0)
    assert population_stability_index(reference,[x+100 for x in reference])>0.1

def test_psi_rejects_invalid_samples():
    with pytest.raises(ValueError): population_stability_index([1],[1])
