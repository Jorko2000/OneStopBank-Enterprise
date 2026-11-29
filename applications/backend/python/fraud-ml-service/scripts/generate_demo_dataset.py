"""Create deterministic SYNTHETIC examples for local model-pipeline demonstrations only."""
import csv, random
from pathlib import Path

rng = random.Random(20261129)
out = Path(__file__).resolve().parents[1] / "data" / "synthetic_fraud_training.csv"
fields = ["amount_minor", "transactions_last_hour", "transactions_last_5m", "cumulative_amount_24h_minor", "new_device", "new_beneficiary", "country_changed", "ip_country_mismatch", "channel", "is_fraud"]
with out.open("w", newline="", encoding="utf-8") as handle:
    writer = csv.DictWriter(handle, fieldnames=fields); writer.writeheader()
    for i in range(600):
        fraud = int(rng.random() < 0.18)
        row = {
            "amount_minor": rng.randint(500000, 5000000) if fraud else rng.randint(100, 250000),
            "transactions_last_hour": rng.randint(4, 15) if fraud else rng.randint(0, 4),
            "transactions_last_5m": rng.randint(2, 8) if fraud else rng.randint(0, 2),
            "cumulative_amount_24h_minor": rng.randint(4000000, 15000000) if fraud else rng.randint(100, 3000000),
            "new_device": int(fraud and rng.random() < .75 or rng.random() < .08),
            "new_beneficiary": int(fraud and rng.random() < .8 or rng.random() < .1),
            "country_changed": int(fraud and rng.random() < .5 or rng.random() < .03),
            "ip_country_mismatch": int(fraud and rng.random() < .55 or rng.random() < .02),
            "channel": rng.choice(["WEB", "MOBILE", "BRANCH", "API"]), "is_fraud": fraud,
        }
        writer.writerow(row)
print(f"Wrote {600} synthetic rows to {out}")
