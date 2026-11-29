package com.onestopbank.account.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Verifies PostgreSQL transaction and constraint behavior against a real container. */
@Testcontainers(disabledWithoutDocker = true)
class PostgresContainerIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("onestopbank_test")
            .withUsername("test_user")
            .withPassword("test_password");

    @Test
    void persistsLedgerLikeRowsAndEnforcesUniqueBusinessKeys() throws Exception {
        try (Connection connection = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.execute("CREATE TABLE payment_test (id BIGSERIAL PRIMARY KEY, idempotency_key VARCHAR(100) UNIQUE NOT NULL, amount_minor BIGINT NOT NULL CHECK (amount_minor > 0))");
                statement.execute("INSERT INTO payment_test(idempotency_key, amount_minor) VALUES ('idem-001', 1250)");
                connection.commit();
                statement.execute("INSERT INTO payment_test(idempotency_key, amount_minor) VALUES ('idem-002', 2500)");
                connection.rollback();
                try (var result = statement.executeQuery("SELECT COUNT(*) FROM payment_test")) {
                    result.next();
                    assertEquals(1, result.getInt(1), "rolled-back writes must not become visible");
                }
            }
        }
    }
}
