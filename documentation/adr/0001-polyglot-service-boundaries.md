# ADR 0001: Polyglot Service Boundaries

- Status: Accepted
- Decision: Java owns core banking workflows and ledger posting; Go owns high-concurrency
  workers and risk-signal processing; Python owns ML and AI workloads; TypeScript owns
  web and real-time delivery experiences.

## Rationale

The languages are selected for workload fit, not novelty. Java offers mature transaction
and enterprise frameworks. Go provides simple concurrency and efficient deployment for
bounded workers. Python has the strongest ecosystem for ML experimentation and serving.
TypeScript supports maintainable web applications.

## Consequences

- API and event contracts must be language-neutral and versioned.
- Each language requires its own build, test, security and observability pipeline.
- Operational complexity increases; service boundaries must justify that cost.
