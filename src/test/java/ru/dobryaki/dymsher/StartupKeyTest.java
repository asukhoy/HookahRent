package ru.dobryaki.dymsher;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.util.*;
import java.util.stream.Stream;

/**
 * SR-DS-07 · D-04. The existing test calls the SecurityConfig constructor with a 3-byte key. That
 * proves the check exists, not that the application refuses to start and never opens its port.
 * Here the real application is started with the prod profile against its own schema.
 */
@ExtendWith(OutputCaptureExtension.class)
@DisplayName("SR-DS-07 · запуск приложения без стойкого ключа JWT")
class StartupKeyTest {
    static String schema;

    @BeforeAll
    static void createSchema() {
        schema = TestDatabase.createSchema();
    }

    @AfterAll
    static void dropSchema() {
        TestDatabase.drop(schema);
    }

    static int freePort() throws IOException {
        try (var socket = new ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress())) {
            return socket.getLocalPort();
        }
    }

    static boolean listening(int port) {
        try (var socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 500);
            return true;
        } catch (IOException refused) {
            return false;
        }
    }

    static String[] args(int port, String key) {
        var args =
                new ArrayList<>(
                        List.of(
                                "--spring.profiles.active=prod",
                                "--server.address=127.0.0.1",
                                "--server.port=" + port,
                                "--spring.datasource.url=" + TestDatabase.url() + "?currentSchema=" + schema,
                                "--spring.datasource.username=" + TestDatabase.user(),
                                "--spring.datasource.password=" + TestDatabase.password(),
                                "--spring.main.banner-mode=off"));
        if (key != null) args.add("--JWT_SECRET=" + key);
        return args.toArray(String[]::new);
    }

    static String random(int bytes) {
        return Base64.getEncoder().encodeToString(new SecureRandom().generateSeed(bytes));
    }

    static Stream<Arguments> weakKeys() {
        return Stream.of(
                Arguments.of("missing", null, "Could not resolve placeholder 'JWT_SECRET'"),
                Arguments.of("empty", "", "JWT_SECRET requires 256 bits"),
                Arguments.of("16 bytes", random(16), "JWT_SECRET requires 256 bits"),
                Arguments.of("31 bytes", random(31), "JWT_SECRET requires 256 bits"),
                Arguments.of("not Base64", "not-base64-secret-value!", "Illegal base64"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("weakKeys")
    @DisplayName("ключ отсутствует, пустой, короче 256 бит или не Base64: запуск прерван")
    void refusesToStart(String label, String key, String reason, CapturedOutput output)
            throws Exception {
        assumeTrue(System.getenv("JWT_SECRET") == null, "JWT_SECRET is set in the environment");
        int port = freePort();
        Throwable failure =
                assertThrows(
                        Throwable.class,
                        () -> new SpringApplicationBuilder(DymsherApplication.class).run(args(port, key)),
                        label);
        var messages = new StringBuilder();
        for (Throwable t = failure; t != null; t = t.getCause()) messages.append(t).append('\n');
        assertTrue(messages.toString().contains(reason), messages.toString());
        assertFalse(listening(port), "the port must stay closed");
        if (key != null && !key.isEmpty()) {
            assertFalse(messages.toString().contains(key), "the key leaks into the error");
            assertFalse(output.getAll().contains(key), "the key leaks into the log");
        }
    }

    @Test
    @DisplayName("контроль: с ключом 256 бит приложение принимает запросы, ключа нет в журнале")
    void startsWithFullLengthKey(CapturedOutput output) throws Exception {
        int port = freePort();
        String key = random(32);
        try (var app = new SpringApplicationBuilder(DymsherApplication.class).run(args(port, key))) {
            assertTrue(listening(port));
            var response =
                    HttpClient.newHttpClient()
                            .send(
                                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/actuator/health")).build(),
                                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, response.statusCode());
            assertFalse(output.getAll().contains(key), "the key leaks into the log");
        }
        assertFalse(listening(port));
    }
}
