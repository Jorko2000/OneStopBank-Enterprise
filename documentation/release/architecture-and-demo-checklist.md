# Architecture and interview demo checklist

## Before a live demo

- [ ] Start only the services required for the chosen scenario.
- [ ] Verify Docker Compose configuration and environment variables.
- [ ] Confirm Keycloak realm/client/audience settings.
- [ ] Confirm PostgreSQL migrations have run successfully.
- [ ] Confirm Kafka topics and consumer groups exist.
- [ ] Confirm Redis is reachable if the Redis feature-store mode is enabled.
- [ ] Check service health endpoints and correlation IDs.
- [ ] Use synthetic accounts and non-sensitive demo data only.
- [ ] Prepare one successful transfer, one rejected transfer, one duplicate command and one recovery example.
- [ ] Explain the distinction between unit tests, static validation, integration tests and live deployment evidence.

## Architecture discussion prompts

1. Why is the ledger the source of truth for posted money movements?
2. Why are payment commands idempotent and events at-least-once?
3. How do inbox/outbox patterns close database/broker dual-write gaps?
4. How does the saga compensate a reservation when downstream execution fails?
5. Why should fraud ML be decision support with governance and delayed-label monitoring?
6. How are service identities, JWT audiences and operator roles enforced?
7. Which components need durable shared state before horizontal scaling?
8. What additional evidence is needed before a production rollout?

## Claims to avoid

- Do not say all services are fully integrated or production-ready.
- Do not say the platform connects to SWIFT, SEPA, card networks or real banks.
- Do not describe synthetic-data ML metrics as real fraud accuracy.
- Do not claim exactly-once delivery or zero duplicate risk across external rails.
- Do not claim cloud deployment, penetration testing, PCI certification or regulatory approval without separate evidence.
