"""Dependency-free structural checks for reliability policy artifacts."""
from pathlib import Path
import csv

ROOT = Path(__file__).resolve().parents[2]


def main():
    slo = (ROOT / "platform/reliability/slo-policy.yml").read_text()
    retry = (ROOT / "platform/reliability/retry-timeout-policy.yml").read_text()
    assert "99.9" in slo and "errorBudgetPolicy" in slo
    assert "neverRetry" in retry and "ledger_posting" in retry
    assert "idempotency key" in retry
    with (ROOT / "tests/reliability/failure-mode-matrix.csv").open(newline="") as f:
        rows = list(csv.DictReader(f))
    assert len(rows) >= 8
    assert all(row["scenario"] and row["expected_behavior"] and row["verification"] for row in rows)
    assert len({row["scenario"] for row in rows}) == len(rows)
    print(f"Reliability policy checks passed: {len(rows)} failure scenarios")


if __name__ == "__main__":
    main()
