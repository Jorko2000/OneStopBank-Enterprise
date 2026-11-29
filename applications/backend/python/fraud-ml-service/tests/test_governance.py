import pytest
from app.governance import store

@pytest.fixture(autouse=True)
def isolated_db(tmp_path, monkeypatch):
    monkeypatch.setattr(store, 'DB', tmp_path / 'governance.db')

def test_registration_and_champion_promotion_audit():
    store.register_model('fraud-v1','/models/v1.joblib',{'roc_auc':0.91})
    store.promote('fraud-v1','risk-committee','validated offline evaluation approved')
    row=store.registry()[0]
    assert row['status']=='CHAMPION'
    assert row['approvedBy']=='risk-committee'
    assert store.audit()[0]['action']=='PROMOTE_CHAMPION'

def test_champion_replacement_archives_previous_champion():
    store.register_model('fraud-v1','/m/1',{})
    store.register_model('fraud-v2','/m/2',{})
    store.promote('fraud-v1','alice','initial approved release')
    store.promote('fraud-v2','bob','challenger passed governance review')
    statuses={r['version']:r['status'] for r in store.registry()}
    assert statuses=={'fraud-v2':'CHAMPION','fraud-v1':'ARCHIVED'}

def test_rollback_restores_archived_version():
    store.register_model('v1','/m/1',{}); store.register_model('v2','/m/2',{})
    store.promote('v1','alice','initial approved model')
    store.promote('v2','bob','approved replacement model')
    store.rollback('v1','carol','rollback after monitored quality regression')
    statuses={r['version']:r['status'] for r in store.registry()}
    assert statuses=={'v2':'ARCHIVED','v1':'CHAMPION'}

def test_prediction_feedback_metrics_are_computed_from_delayed_labels():
    store.register_model('v1','/m/1',{})
    store.log_prediction('p1','v1',.9,1); store.log_prediction('p2','v1',.2,0)
    store.label_prediction('p1',1); store.label_prediction('p2',1)
    summary=store.monitoring_summary('v1')
    assert summary['predictions']==2 and summary['labeledPredictions']==2
    assert summary['precision']==1.0 and summary['recall']==0.5
    assert summary['f1']==0.6667

def test_duplicate_label_and_unknown_prediction_are_rejected():
    store.log_prediction('p1','v1',.7,1)
    store.label_prediction('p1',1)
    with pytest.raises(KeyError): store.label_prediction('p1',0)
    with pytest.raises(KeyError): store.label_prediction('missing',0)

def test_invalid_probability_is_rejected():
    with pytest.raises(ValueError): store.log_prediction('p1','v1',1.2,1)
