package ru.dobryaki.dymsher;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;

/**
 * Connection settings for the dedicated test database.
 *
 * <p>TEST_DB_URL, TEST_DB_USER and TEST_DB_PASSWORD take precedence. Without them a disposable
 * PostgreSQL 16 container is started through Testcontainers, which requires Docker. Every Spring
 * context gets its own schema, removed when the JVM exits.
 */
final class TestDatabase {
    private static String url;
    private static String user;
    private static String password;

    private TestDatabase() {}

    private static synchronized void init() {
        if (url != null) return;
        String configured = System.getenv("TEST_DB_URL");
        if (configured != null && !configured.isBlank()) {
            if (configured.contains("?"))
                throw new IllegalArgumentException(
                        "Set TEST_DB_URL to a dedicated PostgreSQL database without query"
                                + " parameters");
            url = configured;
            user = System.getenv("TEST_DB_USER");
            password = System.getenv("TEST_DB_PASSWORD");
            return;
        }
        if (!org.testcontainers.DockerClientFactory.instance().isDockerAvailable())
            throw new IllegalStateException(
                    "Set TEST_DB_URL, TEST_DB_USER and TEST_DB_PASSWORD for a dedicated test"
                            + " database, or make Docker available for Testcontainers");
        String secret = UUID.randomUUID().toString();
        var container =
                new org.testcontainers.postgresql.PostgreSQLContainer("postgres:16-alpine")
                        .withDatabaseName("server_tests")
                        .withUsername("dymsher")
                        .withPassword(secret);
        container.start();
        url =
                "jdbc:postgresql://"
                        + container.getHost()
                        + ":"
                        + container.getMappedPort(5432)
                        + "/server_tests";
        user = "dymsher";
        password = secret;
    }

    static String url() {
        init();
        return url;
    }

    static String user() {
        init();
        return user;
    }

    static String password() {
        init();
        return password;
    }

    static Connection connect(String schema) throws SQLException {
        return DriverManager.getConnection(
                schema == null ? url() : url() + "?currentSchema=" + schema, user(), password());
    }

    static void execute(String sql) {
        try (var conn = connect(null);
                var st = conn.createStatement()) {
            st.execute(sql);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Creates a unique schema and drops it when the JVM exits. */
    static String createSchema() {
        String schema = "t_" + UUID.randomUUID().toString().replace("-", "");
        execute("create schema " + schema);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> drop(schema)));
        return schema;
    }

    static void drop(String schema) {
        try {
            execute("drop schema if exists " + schema + " cascade");
        } catch (RuntimeException ignored) {
            // The database may already be gone when the JVM stops.
        }
    }
}
