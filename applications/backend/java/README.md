# Java services

Spring Boot services own enterprise business capabilities. Start with account-service.
Subsequent modules should follow the same conventions: API, application, domain and
infrastructure packages; Bean Validation at boundaries; explicit domain invariants;
Flyway migrations; Testcontainers integration tests; Actuator and OpenTelemetry.
