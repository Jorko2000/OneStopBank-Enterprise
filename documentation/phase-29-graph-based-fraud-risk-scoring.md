# Phase 29 — Graph-Based Fraud Risk Scoring

## Delivered

- The Go transaction graph snapshot now includes deterministic `riskFindings`.
- Repeated directed counterparty transfers can produce explainable findings.
- Three-account same-currency directed cycles produce circular-flow findings.
- High repetition count and high aggregate minor-unit value increase heuristic priority.
- Each finding includes a stable pattern key, risk score (0–100), severity, involved account IDs, currency, observed transfer count, aggregate amount and reason codes.
- Angular `/transaction-network` now displays the graph risk findings and reason codes.

## Baseline heuristic policy

| Signal | Score contribution |
|---|---:|
| Two or more directed transfers between same accounts | +25 |
| Five or more directed transfers | +20 |
| Aggregate amount at least 1,000,000 minor units | +15 |
| Directed three-account cycle in same currency | Base 65 |
| Cycle aggregate at least 1,000,000 minor units | +15 |

Scores are capped at 100. Severity is LOW below 40, MEDIUM from 40 through 69, HIGH at 70 and above. A finding is emitted for repeated-edge score >=25 or any detected qualifying cycle.

## API

`GET /v1/analytics/graph` now returns `riskFindings` in addition to graph topology and aggregate metrics.

## Important limitations

- Scores are explainable heuristic priority scores, not calibrated probabilities, supervised model outputs or proof of fraud.
- Thresholds are fixed constants in this phase; configurable policy and versioned thresholds are planned for Phase 30.
- Only repeated directed edges and same-currency three-account cycles are scored. Multi-hop path search, time-window velocity, shared beneficiaries and account ownership resolution are not yet included.
- No automated account freeze, transaction rejection or regulatory decision is triggered by these findings.
- Graph data remains in local JSONL journals and is not horizontally scalable.
- API authentication hardening remains a Phase 31 item.
