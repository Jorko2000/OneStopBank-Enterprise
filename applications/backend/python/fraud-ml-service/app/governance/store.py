from __future__ import annotations
import json, os, sqlite3
from datetime import datetime, timezone
from pathlib import Path

DB = Path(os.getenv("FRAUD_GOVERNANCE_DB", "/tmp/onestopbank-fraud-governance.db"))

def _connect():
    DB.parent.mkdir(parents=True, exist_ok=True)
    db=sqlite3.connect(DB, timeout=10)
    db.row_factory=sqlite3.Row
    db.execute("PRAGMA journal_mode=WAL")
    db.executescript("""
    CREATE TABLE IF NOT EXISTS model_versions(
      version TEXT PRIMARY KEY, artifact_path TEXT NOT NULL, status TEXT NOT NULL CHECK(status IN ('CANDIDATE','CHALLENGER','CHAMPION','REJECTED','ARCHIVED')),
      metrics_json TEXT NOT NULL, created_at TEXT NOT NULL, approved_by TEXT, approved_at TEXT);
    CREATE TABLE IF NOT EXISTS model_governance_audit(
      audit_id INTEGER PRIMARY KEY AUTOINCREMENT, version TEXT NOT NULL, action TEXT NOT NULL,
      actor TEXT NOT NULL, reason TEXT NOT NULL, occurred_at TEXT NOT NULL);
    CREATE TABLE IF NOT EXISTS prediction_log(
      prediction_id TEXT PRIMARY KEY, model_version TEXT NOT NULL, probability REAL NOT NULL CHECK(probability BETWEEN 0 AND 1),
      predicted_label INTEGER NOT NULL CHECK(predicted_label IN (0,1)), created_at TEXT NOT NULL, actual_label INTEGER CHECK(actual_label IN (0,1)), labeled_at TEXT);
    CREATE INDEX IF NOT EXISTS idx_prediction_model_time ON prediction_log(model_version,created_at);
    """)
    return db

def register_model(version:str, artifact_path:str, metrics:dict):
    with _connect() as db:
        db.execute("INSERT INTO model_versions(version,artifact_path,status,metrics_json,created_at) VALUES(?,?,'CANDIDATE',?,?)",
                   (version,artifact_path,json.dumps(metrics,sort_keys=True),_now()))

def promote(version:str, actor:str, reason:str, status:str='CHAMPION'):
    if status not in {'CHAMPION','CHALLENGER'}: raise ValueError('promotion status must be CHAMPION or CHALLENGER')
    with _connect() as db:
        row=db.execute('SELECT version FROM model_versions WHERE version=?',(version,)).fetchone()
        if not row: raise KeyError('model version not registered')
        if status=='CHAMPION': db.execute("UPDATE model_versions SET status='ARCHIVED' WHERE status='CHAMPION'")
        db.execute('UPDATE model_versions SET status=?,approved_by=?,approved_at=? WHERE version=?',(status,actor,_now(),version))
        db.execute('INSERT INTO model_governance_audit(version,action,actor,reason,occurred_at) VALUES(?,?,?,?,?)',(version,'PROMOTE_'+status,actor,reason,_now()))

def rollback(version:str, actor:str, reason:str):
    with _connect() as db:
        row=db.execute("SELECT version FROM model_versions WHERE version=? AND status IN ('CHALLENGER','ARCHIVED','CANDIDATE')",(version,)).fetchone()
        if not row: raise KeyError('rollback target is not eligible')
        db.execute("UPDATE model_versions SET status='ARCHIVED' WHERE status='CHAMPION'")
        db.execute("UPDATE model_versions SET status='CHAMPION',approved_by=?,approved_at=? WHERE version=?",(actor,_now(),version))
        db.execute('INSERT INTO model_governance_audit(version,action,actor,reason,occurred_at) VALUES(?,?,?,?,?)',(version,'ROLLBACK_TO_CHAMPION',actor,reason,_now()))

def log_prediction(prediction_id:str, version:str, probability:float, predicted_label:int):
    if not 0 <= probability <= 1 or predicted_label not in (0,1): raise ValueError('invalid prediction values')
    with _connect() as db:
        db.execute('INSERT INTO prediction_log(prediction_id,model_version,probability,predicted_label,created_at) VALUES(?,?,?,?,?)',(prediction_id,version,probability,predicted_label,_now()))

def label_prediction(prediction_id:str, actual_label:int):
    if actual_label not in (0,1): raise ValueError('actual_label must be 0 or 1')
    with _connect() as db:
        cur=db.execute('UPDATE prediction_log SET actual_label=?,labeled_at=? WHERE prediction_id=? AND actual_label IS NULL',(actual_label,_now(),prediction_id))
        if cur.rowcount != 1: raise KeyError('prediction not found or already labeled')

def monitoring_summary(version:str):
    with _connect() as db:
        rows=db.execute('SELECT probability,predicted_label,actual_label FROM prediction_log WHERE model_version=?',(version,)).fetchall()
    labeled=[r for r in rows if r['actual_label'] is not None]
    if not labeled: return {'modelVersion':version,'predictions':len(rows),'labeledPredictions':0,'precision':None,'recall':None,'f1':None}
    tp=sum(r['predicted_label']==1 and r['actual_label']==1 for r in labeled)
    fp=sum(r['predicted_label']==1 and r['actual_label']==0 for r in labeled)
    fn=sum(r['predicted_label']==0 and r['actual_label']==1 for r in labeled)
    precision=tp/(tp+fp) if tp+fp else 0.0; recall=tp/(tp+fn) if tp+fn else 0.0
    f1=2*precision*recall/(precision+recall) if precision+recall else 0.0
    return {'modelVersion':version,'predictions':len(rows),'labeledPredictions':len(labeled),'precision':round(precision,4),'recall':round(recall,4),'f1':round(f1,4)}

def registry():
    with _connect() as db: rows=db.execute('SELECT * FROM model_versions ORDER BY created_at DESC').fetchall()
    return [dict(version=r['version'],artifactPath=r['artifact_path'],status=r['status'],metrics=json.loads(r['metrics_json']),createdAt=r['created_at'],approvedBy=r['approved_by'],approvedAt=r['approved_at']) for r in rows]

def audit():
    with _connect() as db: rows=db.execute('SELECT * FROM model_governance_audit ORDER BY audit_id DESC LIMIT 200').fetchall()
    return [dict(r) for r in rows]

def _now(): return datetime.now(timezone.utc).isoformat()
