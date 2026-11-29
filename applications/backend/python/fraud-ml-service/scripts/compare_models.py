from pathlib import Path
import csv, sys
ROOT=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT))
from app.ml.advanced import compare_models
p=ROOT/'data/synthetic_fraud_training.csv'
with p.open(newline='',encoding='utf-8') as f: rows=list(csv.DictReader(f))
for r in rows:
    for k in ('amount_minor','transactions_last_hour','transactions_last_5m','cumulative_amount_24h_minor','is_fraud'): r[k]=int(r[k])
    for k in ('new_device','new_beneficiary','country_changed','ip_country_mismatch'): r[k]=bool(int(r[k]))
print(compare_models(rows,ROOT/'artifacts/registry'))
