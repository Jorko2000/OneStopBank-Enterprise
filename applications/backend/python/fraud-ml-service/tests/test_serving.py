from pathlib import Path
import pytest
from app.ml import serving
from app.ml.advanced import compare_models
import csv

BASE=Path(__file__).resolve().parents[1]

def test_serving_loads_and_caches_registered_artifact(tmp_path, monkeypatch):
    records=list(csv.DictReader((BASE/'data/synthetic_fraud_training.csv').open(encoding='utf-8')))
    for row in records:
        for key in ('amount_minor','transactions_last_hour','transactions_last_5m','cumulative_amount_24h_minor','is_fraud'):
            row[key]=int(row[key])
        for key in ('new_device','new_beneficiary','country_changed','ip_country_mismatch'):
            row[key]=bool(int(row[key]))
    compare_models(records,tmp_path)
    monkeypatch.setattr(serving,'_ARTIFACT_ROOT',tmp_path.resolve())
    serving.clear_cache()
    result=serving.score('approved-rf-v1','random_forest.joblib',{'amount_minor':50000,'channel':'WEB'})
    assert result['modelVersion']=='approved-rf-v1'
    assert 0 <= result['fraudProbability'] <= 1
    assert len(serving._cache)==1
    serving.score('approved-rf-v1','random_forest.joblib',{'amount_minor':50000,'channel':'WEB'})
    assert len(serving._cache)==1

def test_serving_rejects_path_escape(tmp_path, monkeypatch):
    monkeypatch.setattr(serving,'_ARTIFACT_ROOT',tmp_path.resolve())
    with pytest.raises(ValueError):
        serving.resolve_artifact('../outside.joblib')

def test_serving_rejects_missing_artifact(tmp_path, monkeypatch):
    monkeypatch.setattr(serving,'_ARTIFACT_ROOT',tmp_path.resolve())
    with pytest.raises(FileNotFoundError):
        serving.resolve_artifact('missing.joblib')

def test_api_serves_champion_and_runs_challenger_in_shadow(tmp_path, monkeypatch):
    from fastapi.testclient import TestClient
    from app import main
    from app.governance import store
    records=list(csv.DictReader((BASE/'data/synthetic_fraud_training.csv').open(encoding='utf-8')))
    for row in records:
        for key in ('amount_minor','transactions_last_hour','transactions_last_5m','cumulative_amount_24h_minor','is_fraud'):
            row[key]=int(row[key])
        for key in ('new_device','new_beneficiary','country_changed','ip_country_mismatch'):
            row[key]=bool(int(row[key]))
    compare_models(records,tmp_path)
    monkeypatch.setattr(serving,'_ARTIFACT_ROOT',tmp_path.resolve())
    monkeypatch.setattr(store,'DB',tmp_path/'governance.db')
    serving.clear_cache()
    store.register_model('champion-v1','random_forest.joblib',{})
    store.promote('champion-v1','reviewer','validated candidate')
    store.register_model('challenger-v2','gradient_boosting.joblib',{})
    store.promote('challenger-v2','reviewer','shadow evaluation','CHALLENGER')
    client=TestClient(main.app)
    payload={'amount_minor':50000,'channel':'WEB'}
    response=client.post('/v1/fraud/serving/score',json=payload)
    assert response.status_code==200, response.text
    body=response.json()
    assert body['champion']['modelVersion']=='champion-v1'
    assert body['challengerShadow']['modelVersion']=='challenger-v2'
    assert body['challengerAffectsDecision'] is False
    assert store.monitoring_summary('champion-v1')['predictions']==1
