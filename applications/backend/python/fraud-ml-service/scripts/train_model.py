"""Train an experimental model from a labeled CSV containing is_fraud (0/1)."""
import argparse, csv, sys
from pathlib import Path
BASE = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(BASE))
from app.ml.model import train_model

parser = argparse.ArgumentParser()
parser.add_argument("--data", default="data/synthetic_fraud_training.csv")
parser.add_argument("--artifact", default="artifacts/fraud-model.joblib")
args = parser.parse_args()
base = BASE
data = Path(args.data); data = data if data.is_absolute() else base / data
artifact = Path(args.artifact); artifact = artifact if artifact.is_absolute() else base / artifact
with data.open(newline="", encoding="utf-8") as f:
    rows = list(csv.DictReader(f))
for row in rows:
    for key in ("amount_minor", "transactions_last_hour", "transactions_last_5m", "cumulative_amount_24h_minor", "is_fraud"):
        row[key] = int(row[key])
    for key in ("new_device", "new_beneficiary", "country_changed", "ip_country_mismatch"):
        row[key] = bool(int(row[key]))
metadata = train_model(rows, artifact)
print(metadata)
