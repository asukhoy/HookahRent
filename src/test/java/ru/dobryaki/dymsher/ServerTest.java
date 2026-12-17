package ru.dobryaki.dymsher;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import tools.jackson.databind.*;

import java.net.*;
import java.net.http.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.profiles.active=dev", "server.address=127.0.0.1"})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
// The schema is dropped in cleanup(); without closing the context its scheduled maintain() keeps
// running against the dropped schema and takes the shared advisory lock during later classes.
@org.springframework.test.annotation.DirtiesContext
class ServerTest {
    static final String SCHEMA = "test_" + UUID.randomUUID().toString().replace("-", "");
    static final String PASSWORD = UUID.randomUUID().toString();
    static final String URL = TestDatabase.url();
    static final String USER = TestDatabase.user();
    static final String PASS = TestDatabase.password();
    static final String KEY =
            Base64.getEncoder().encodeToString(new java.security.SecureRandom().generateSeed(32));

    static void sql(String ddl) throws SQLException {
        try (Connection conn = DriverManager.getConnection(URL, USER, PASS);
                Statement st = conn.createStatement()) {
            st.execute(ddl);
        }
    }

    @DynamicPropertySource
    static void setup(DynamicPropertyRegistry registry) throws SQLException {
        if (URL == null || URL.contains("?"))
            throw new IllegalArgumentException(
                    "Set TEST_DB_URL to a dedicated PostgreSQL database without query parameters");
        sql("create schema " + SCHEMA);
        registry.add("spring.datasource.url", () -> URL + "?currentSchema=" + SCHEMA);
        registry.add("spring.datasource.username", () -> USER);
        registry.add("spring.datasource.password", () -> PASS);
        registry.add("JWT_SECRET", () -> KEY);
        registry.add("DEMO_PASSWORD", () -> PASSWORD);
    }

    @AfterAll
    void cleanup() throws Exception {
        sql("drop schema " + SCHEMA + " cascade");
    }

    @LocalServerPort int port;
    @Autowired JdbcTemplate db;
    @Autowired Rentals rentals;
    final ObjectMapper json = new ObjectMapper();
    final HttpClient http =
            Boolean.getBoolean("localZap")
                    ? HttpClient.newBuilder()
                            .proxy(ProxySelector.of(new InetSocketAddress("127.0.0.1", 18652)))
                            .build()
                    : HttpClient.newHttpClient();
    String c, a, b, admin, other;
    long clientId, partnerId;
    static final String A = "PT-0001", B = "PT-0002";
    static final Map<String, String> reason = Map.of("reason", "Проверка");

    HttpResponse<String> send(String method, String path, String token, Object body, String point)
            throws Exception {
        var req =
                HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                        .timeout(java.time.Duration.ofSeconds(15))
                        .header("Content-Type", "application/json");
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (point != null) req.header("X-Point-Code", point);
        return http.send(
                req.method(
                                method,
                                body == null
                                        ? HttpRequest.BodyPublishers.noBody()
                                        : HttpRequest.BodyPublishers.ofString(
                                                json.writeValueAsString(body)))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }

    JsonNode call(int status, String method, String path, String token, Object body)
            throws Exception {
        if (checkedOperations != null && status == 200 && path.startsWith("admin/"))
            assertAdminOnly(method, path, body);
        var r = send(method, "/api/" + path, token, body, null);
        assertEquals(status, r.statusCode(), path);
        assertTrue(r.headers().firstValue("X-Request-ID").isPresent());
        return json.readTree(r.body());
    }

    JsonNode get(String path, String token) throws Exception {
        return call(200, "GET", path, token, null);
    }

    JsonNode post(String path, String token, Object body) throws Exception {
        return call(200, "POST", path, token, body);
    }

    String login(String name) throws Exception {
        return post(
                        "auth/login",
                        null,
                        Map.of("email", name + "@demo.dymsher", "password", PASSWORD))
                .get("accessToken")
                .asString();
    }

    @BeforeAll
    void setupRoles() throws Exception {
        a = login("partner");
        b = login("partner-b");
        admin = login("admin");
        c = login("client");
        clientId = get("auth/me", c).get("id").asLong();
        partnerId = get("auth/me", a).get("id").asLong();
        post(
                "auth/register",
                null,
                Map.of(
                        "email",
                        "other@demo.dymsher",
                        "phone",
                        "+71111111111",
                        "adultConfirmed",
                        true,
                        "password",
                        PASSWORD));
        other = login("other");
    }

    @BeforeEach
    void reset() {
        assertEquals(SCHEMA, db.queryForObject("select current_schema()", String.class));
        db.update("delete from dispute");
        db.update("delete from rental");
        db.update("delete from point_code_guard");
        db.update("delete from login_attempt");
        db.update(
                "update app_user set has_debt=false,status='ACTIVE',partner_point_id=case when"
                        + " email='partner@demo.dymsher' then (select id from point where"
                        + " code='PT-0001') else partner_point_id end");
        db.update(
                "update kit set point_id=(select id from point where code='PT-0001'),status=case"
                        + " when code='KIT-0013' then 'READY' else 'NEEDS_SANITATION' end");
    }

    JsonNode book() throws Exception {
        return post("bookings", c, Map.of("pointCode", A));
    }

    Map<String, String> issue(JsonNode r) {
        return Map.of("bookingCode", r.get("booking_code").asString());
    }

    JsonNode active() throws Exception {
        var r = book();
        post("partner/issue", a, issue(r));
        return r;
    }

    static final Map<String, String> kit = Map.of("kitCode", "KIT-0013");

    @Test
    void roles() throws Exception {
        get("points", null);
        get("tariffs", null);
        for (var path : List.of("rentals", "partner/kits", "admin/accounts")) {
            call(401, "GET", path, null, null);
            for (String token : List.of(c, a, admin)) {
                if (path.equals("partner/kits") && token.equals(admin)) continue;
                boolean allowed =
                        path.equals("rentals")
                                ? token.equals(c)
                                : path.startsWith("partner")
                                        ? token.equals(a)
                                        : token.equals(admin);
                call(allowed ? 200 : 403, "GET", path, token, null);
            }
        }
        assertEquals(403, send("GET", "/api/partner/kits", a, null, B).statusCode());
        assertEquals(200, send("GET", "/api/partner/kits", admin, null, B).statusCode());
        call(401, "GET", "auth/me", "demo-client", null);
        call(401, "GET", "auth/me", c + "abc", null);
    }

    @Test
    void validation() throws Exception {
        call(
                400,
                "POST",
                "auth/register",
                null,
                Map.of(
                        "adultConfirmed",
                        false,
                        "email",
                        "under@example.org",
                        "phone",
                        "+72222222222",
                        "password",
                        PASSWORD));
        call(400, "POST", "bookings", c, Map.of("pointCode", A, "clientId", 1));
        call(
                400,
                "POST",
                "auth/register",
                null,
                Map.of(
                        "role",
                        "ADMIN",
                        "adultConfirmed",
                        true,
                        "email",
                        "new@example.org",
                        "phone",
                        "+72222222222",
                        "password",
                        PASSWORD));
        assertTrue(
                db.queryForObject(
                                "select password_hash from app_user where id=?",
                                String.class,
                                clientId)
                        .startsWith("$2"));
        assertTrue(get("rentals", c).isEmpty());
    }

    @Test
    void ownerOnly() throws Exception {
        var r = book();
        long id = r.get("id").asLong();
        call(404, "GET", "rentals/" + id, other, null);
        call(404, "POST", "bookings/" + id + "/cancel", other, null);
        call(404, "POST", "rentals/" + id + "/disputes", other, Map.of("description", "test"));
        assertEquals("BOOKED", get("rentals/" + id, c).get("status").asString());
        post("bookings/" + id + "/cancel", c, null);
        call(404, "POST", "partner/issue", a, issue(r));
    }

    @Test
    void crossPointReturnAndCleaning() throws Exception {
        var r = book();
        String visible = get("partner/bookings", a).toString();
        assertFalse(
                visible.contains("booking_code")
                        || visible.contains("client_id")
                        || visible.contains("@"));
        call(404, "POST", "partner/issue", b, issue(r));
        post("partner/issue", a, issue(r));
        call(404, "POST", "partner/issue", a, issue(r));
        call(400, "POST", "partner/return", b, Map.of("kitCode", "KIT-0014"));
        assertEquals(150, post("partner/return", b, kit).get("cost").asInt());
        call(409, "POST", "bookings", other, Map.of("pointCode", B));
        var clean = Map.of("result", "CLEANED");
        call(404, "POST", "partner/kits/KIT-0013/sanitation", a, clean);
        post("partner/kits/KIT-0013/sanitation", b, clean);
        post("bookings", other, Map.of("pointCode", B));
        assertEquals("PT-0002", get("rentals", c).get(0).get("return_point").asString());
    }

    @Test
    void race() throws Exception {
        var gate = new CountDownLatch(1);
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Integer>> calls = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                String token = i % 2 == 0 ? c : other;
                calls.add(
                        pool.submit(
                                () -> {
                                    gate.await();
                                    return send(
                                                    "POST",
                                                    "/api/bookings",
                                                    token,
                                                    Map.of("pointCode", A),
                                                    null)
                                            .statusCode();
                                }));
            }
            gate.countDown();
            int success = 0;
            for (var result : calls) {
                if (result.get() == 200) success++;
                else assertEquals(409, result.get());
            }
            assertEquals(1, success);
            assertEquals(1, db.queryForObject("select count(*) from rental", Integer.class));
        }
    }

    @Test
    void loginLimit() throws Exception {
        for (int i = 0; i < 5; i++)
            call(
                    401,
                    "POST",
                    "auth/login",
                    null,
                    Map.of("email", "other@demo.dymsher", "password", "bad"));
        call(
                429,
                "POST",
                "auth/login",
                null,
                Map.of("email", "other@demo.dymsher", "password", PASSWORD));
    }

    @Test
    void codeLimit() throws Exception {
        var r = book();
        for (int i = 0; i < 5; i++)
            call(404, "POST", "partner/issue", a, Map.of("bookingCode", "000000"));
        call(429, "POST", "partner/issue", a, issue(r));
        db.update(
                "update point_code_guard set locked_until=now()-interval '1"
                        + " second',window_start=now()-interval '11 minutes'");
        post("partner/issue", a, issue(r));
    }

    @Test
    void expiry() throws Exception {
        var r = book();
        db.update("update rental set booking_expires_at=now()-interval '1 second'");
        call(404, "POST", "partner/issue", a, issue(r));
        rentals.maintain();
        assertEquals("CANCELLED", get("rentals", c).get(0).get("status").asString());
        book();
    }

    @Test
    void overdue() throws Exception {
        active();
        db.update("update rental set started_at=now()-interval '25 hours'");
        rentals.maintain();
        rentals.maintain();
        assertEquals(10000, get("rentals", c).get(0).get("penalty").asInt());
        call(404, "POST", "admin/accounts/" + clientId + "/debt/clear", admin, reason);
        var result = post("partner/return", b, kit);
        assertEquals(500, result.get("penalty").asInt());
        assertEquals(1500, result.get("cost").asInt());
        assertTrue(get("auth/me", c).get("has_debt").asBoolean());
        post("admin/accounts/" + clientId + "/debt/clear", admin, reason);
        assertFalse(get("auth/me", c).get("has_debt").asBoolean());
    }

    @Test
    void dispute() throws Exception {
        var r = active();
        db.update("update rental set started_at=now()-interval '25 hours'");
        rentals.maintain();
        var d =
                post(
                        "rentals/" + r.get("id") + "/disputes",
                        c,
                        Map.of("description", "Вернул вчера"));
        var decision =
                Map.of(
                        "accepted",
                        true,
                        "reason",
                        "Подтверждено",
                        "pointCode",
                        B,
                        "returnedAt",
                        java.time.Instant.now().minusSeconds(24 * 3600 + 60).toString());
        String path = "admin/disputes/" + d.get("id") + "/resolve";
        post(path, admin, decision);
        call(409, "POST", path, admin, decision);
        assertEquals("ACCEPTED", get("disputes", c).get(0).get("status").asString());
        assertFalse(get("auth/me", c).get("has_debt").asBoolean());
        assertEquals(150, get("rentals", c).get(0).get("cost").asInt());
    }

    @Test
    void reassignmentAndRevocation() throws Exception {
        var r = book();
        call(
                200,
                "PUT",
                "admin/partners/" + partnerId + "/point",
                admin,
                Map.of("pointCode", B, "reason", "Смена"));
        call(404, "POST", "partner/issue", a, issue(r));
        post("admin/accounts/" + clientId + "/block", admin, reason);
        call(401, "GET", "auth/me", c, null);
        post("admin/accounts/" + clientId + "/unblock", admin, reason);
        call(401, "GET", "auth/me", c, null);
        c = login("client");
    }

    @Test
    void atomicRollback() throws Exception {
        active();
        db.execute(
                "alter table kit add constraint simulate_failure check(status<>'NEEDS_SANITATION')"
                        + " not valid");
        try {
            call(409, "POST", "partner/return", b, kit);
        } finally {
            db.execute("alter table kit drop constraint simulate_failure");
        }
        assertEquals("ACTIVE", get("rentals", c).get(0).get("status").asString());
        assertEquals(
                "IN_RENT",
                db.queryForObject("select status from kit where code='KIT-0013'", String.class));
        post("partner/return", b, kit);
    }

    @Test
    void auditIsImmutable() throws Exception {
        active();
        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> db.update("delete from audit_event where id=1"));
        assertFalse(get("admin/audit-events", admin).toString().contains("password_hash"));
        assertFalse(get("admin/security-events", admin).isEmpty());
    }

    @Test
    void swagger() throws Exception {
        var spec = json.readTree(send("GET", "/v3/api-docs", null, null, null).body());
        var paths = spec.get("paths");
        int count = 0;
        for (var entry : mapping.getHandlerMethods().entrySet()) {
            for (var pattern : entry.getKey().getPatternValues()) {
                if (!pattern.startsWith("/api/")) continue;
                String path = pattern.replaceAll(":[^}]+}", "}");
                for (var method : entry.getKey().getMethodsCondition().getMethods()) {
                    var op = paths.path(path).path(method.name().toLowerCase(Locale.ROOT));
                    assertTrue(op.has("summary"), method + " " + path);
                    count++;
                }
            }
        }
        assertEquals(39, count);
        assertTrue(paths.path("/api/points").path("get").path("security").isEmpty());
        assertTrue(paths.path("/api/partner/issue").path("post").path("responses").has("429"));

        assertFalse(spec.get("paths").has("/"));
        assertEquals(200, send("GET", "/swagger-ui/index.html", null, null, null).statusCode());
    }

    @Autowired
    @org.springframework.beans.factory.annotation.Qualifier("requestMappingHandlerMapping")
    org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping mapping;

    @Test
    void historyRejectsUnknownParameters() throws Exception {
        var rental = book();
        for (String query : List.of("status=INVALID", "sort=unknown", "other=x")) {
            var error = call(400, "GET", "rentals?" + query, c, null);
            assertTrue(error.has("requestId"));
            assertFalse(error.toString().contains("SQL"));
        }
        assertEquals(rental.get("id"), get("rentals", c).get(0).get("id"));
    }

    @Test
    void securityLogAttributionAndWarning() throws Exception {
        db.update("delete from security_event");
        var logger = (ch.qos.logback.classic.Logger)
                org.slf4j.LoggerFactory.getLogger(SecurityEvents.class);
        var events = new ch.qos.logback.core.read.ListAppender<
                ch.qos.logback.classic.spi.ILoggingEvent>();
        events.list = new CopyOnWriteArrayList<>();
        events.start();
        logger.addAppender(events);
        try {
            var reservation = book();
            long otherId = get("auth/me", other).get("id").asLong();
            for (int i = 1; i <= 10; i++) {
                var denied = call(404, "GET", "rentals/" + reservation.get("id"), other, null);
                awaitEvent(denied);
                String requestId = denied.get("requestId").asString();
                assertEquals(1, db.queryForObject(
                        "select count(*) from security_event where request_id=?::uuid and actor=?"
                        + " and ip='127.0.0.1' and endpoint='GET /api/rentals/{id}'"
                        + " and status=404 and at_time is not null",
                        Integer.class, requestId, Long.toString(otherId)));
                if (i == 10) {
                    org.awaitility.Awaitility.await().until(() -> events.list.stream().anyMatch(event ->
                            event.getLevel() == ch.qos.logback.classic.Level.WARN
                            && event.getFormattedMessage().contains("request=" + requestId)));
                } else {
                    assertTrue(events.list.isEmpty());
                }
            }
            login("client");
            for (int i = 0; i < 6; i++)
                awaitEvent(call(i == 5 ? 429 : 401, "POST", "auth/login", null,
                        Map.of("email", "client@demo.dymsher", "password", "invalid-marker")));
            assertEquals(List.of(200, 401, 401, 401, 401, 401, 429), db.queryForList(
                    "select status from security_event where actor=? and endpoint='POST /api/auth/login'"
                    + " and ip='127.0.0.1' and at_time is not null order by status",
                    Integer.class, Long.toString(clientId)));
            awaitEvent(call(401, "POST", "auth/login", c,
                    Map.of("email", "unknown@example.org", "password", "invalid-marker")));
            assertEquals(1, db.queryForObject(
                    "select count(*) from security_event where actor is null and status=401",
                    Integer.class));
            var unavailable = new SecurityEvents(new Store(db) {
                @Override
                int update(String sql, Object... args) {
                    throw new IllegalStateException("invalid-marker");
                }
            });
            var response = new org.springframework.mock.web.MockHttpServletResponse();
            unavailable.doFilter(new org.springframework.mock.web.MockHttpServletRequest(
                    "POST", "/api/auth/login"), response, (req, res) -> response.setStatus(401));
            assertEquals(401, response.getStatus());
            assertTrue(events.list.stream().anyMatch(event ->
                    event.getLevel() == ch.qos.logback.classic.Level.ERROR
                    && event.getFormattedMessage().contains("Security event storage unavailable request="
                            + response.getHeader("X-Request-ID"))));
            String log = get("admin/security-events", admin).toString() + events.list;
            for (String marker : List.of(PASSWORD, "invalid-marker", "eyJ",
                    reservation.get("booking_code").asString()))
                assertFalse(log.contains(marker));
        } finally {
            logger.detachAppender(events);
            events.stop();
        }
    }

    // Run each valid administrator fixture through all three denied roles first.
    private Set<String> checkedOperations;

    // The filter persists events in finally, after the response may have been flushed.
    private void awaitEvent(JsonNode error) {
        org.awaitility.Awaitility.await().pollDelay(java.time.Duration.ZERO)
                .pollInterval(java.time.Duration.ofMillis(10))
                .atMost(java.time.Duration.ofSeconds(3)).until(() ->
                        Boolean.TRUE.equals(db.queryForObject(
                                "select exists(select from security_event where request_id=?::uuid)",
                                Boolean.class, error.get("requestId").asString())));
    }

    private void assertAdminOnly(String method, String path, Object body) throws Exception {
        long before = db.queryForObject("select count(*) from audit_event", Long.class);
        for (String token : Arrays.asList(null, c, a)) {
            int expected = token == null ? 401 : 403;
            var error = call(expected, method, path, token, body);
            awaitEvent(error);
            assertEquals(1, db.queryForObject(
                    "select count(*) from security_event where request_id=?::uuid and status=?",
                    Integer.class, error.get("requestId").asString(), expected));
            assertEquals(before, db.queryForObject("select count(*) from audit_event", Long.class));
        }
        var match = mapping.getHandlerMethods().keySet().stream()
                .filter(info -> info.getMethodsCondition().getMethods().stream()
                        .anyMatch(m -> m.name().equals(method)))
                .flatMap(info -> info.getPatternValues().stream())
                .filter(pattern -> new org.springframework.web.util.pattern.PathPatternParser()
                        .parse(pattern).matches(org.springframework.http.server.PathContainer
                                .parsePath("/api/" + path)))
                .findFirst().orElseThrow();
        checkedOperations.add(method + " " + match.replaceAll(":[^}]+}", "}"));
    }

    @Test
    void allAdminOperationsRequireAdmin() throws Exception {
        Set<String> expected = new TreeSet<>();
        var paths = json.readTree(send("GET", "/v3/api-docs", null, null, null).body()).get("paths");
        for (String path : paths.propertyNames())
            if (path.startsWith("/api/admin/"))
                for (String method : paths.get(path).propertyNames())
                    expected.add(method.toUpperCase(Locale.ROOT) + " " + path);
        assertEquals(22, expected.size());
        checkedOperations = new TreeSet<>();
        try {
            exerciseCatalog();
            for (String path : List.of("accounts", "accounts/" + clientId, "points",
                    "rentals", "disputes", "audit-events", "security-events"))
                get("admin/" + path, admin);
            var staff = post("admin/partners", admin, Map.of(
                    "email", "matrix@demo.dymsher", "password", PASSWORD,
                    "phone", "+79999990001", "partnerPointCode", A, "reason", "Назначение"));
            call(200, "PUT", "admin/partners/" + staff.get("id") + "/point", admin,
                    Map.of("pointCode", B, "reason", "Перевод"));
            for (String op : List.of("block", "unblock"))
                post("admin/accounts/" + staff.get("id") + "/" + op, admin, reason);
            db.update("update app_user set has_debt=true where id=?", clientId);
            post("admin/accounts/" + clientId + "/debt/clear", admin, reason);
            var r = active();
            var d = post("rentals/" + r.get("id") + "/disputes", c, Map.of("description", "Спор"));
            post("admin/disputes/" + d.get("id") + "/resolve", admin,
                    Map.of("accepted", false, "reason", "Проверено"));
            post("admin/rentals/" + r.get("id") + "/close", admin,
                    Map.of("pointCode", B, "reason", "Возврат"));
            assertEquals(expected, checkedOperations);
        } finally {
            checkedOperations = null;
        }
    }

    @Test
    void catalogCrud() throws Exception {
        exerciseCatalog();
    }

    private void exerciseCatalog() throws Exception {
        var point =
                Map.of(
                        "code",
                        "PT-0003",
                        "address",
                        "ул. Северная",
                        "name",
                        "Север",
                        "reason",
                        "Новая точка");
        post("admin/points", admin, point);
        call(
                200,
                "PUT",
                "admin/points/PT-0003",
                admin,
                Map.of("address", "ул. Южная", "name", "Юг", "reason", "Переезд", "active", true));
        post(
                "admin/kits",
                admin,
                Map.of("code", "KIT-0059", "pointCode", "PT-0003", "reason", "Приём"));
        call(
                200,
                "PUT",
                "admin/kits/KIT-0059",
                admin,
                Map.of("status", "REPAIR", "reason", "Ремонт"));
        post("admin/kits/KIT-0059/move", admin, Map.of("pointCode", B, "reason", "Перемещение"));
        assertEquals("REPAIR", get("admin/kits/KIT-0059", admin).get("status").asString());
        var tariff =
                new HashMap<String, Object>(
                        Map.of(
                                "code",
                                "TF-NEW",
                                "name",
                                "Лето",
                                "currency",
                                "RUB",
                                "hourlyRate",
                                200,
                                "costCap",
                                800,
                                "maxDurationHours",
                                5,
                                "lossFee",
                                5000,
                                "lateReturnFee",
                                500,
                                "reason",
                                "Сезон"));
        post("admin/tariffs", admin, tariff);
        tariff.remove("code");
        tariff.put("active", false);
        call(200, "PUT", "admin/tariffs/TF-NEW", admin, tariff);
        for (String path : List.of("kits/KIT-0059", "points/PT-0003", "tariffs/TF-NEW")) {
            call(200, "DELETE", "admin/" + path, admin, reason);
            call(404, "GET", "admin/" + path, admin, null);
        }
    }

    @Test
    void forcedCloseAndRejection() throws Exception {
        var r = active();
        var d = post("rentals/" + r.get("id") + "/disputes", c, Map.of("description", "Проверить"));
        post(
                "admin/disputes/" + d.get("id") + "/resolve",
                admin,
                Map.of("accepted", false, "reason", "Отклонено"));
        String path = "admin/rentals/" + r.get("id") + "/close";
        call(400, "POST", path, admin, Map.of("pointCode", B));
        assertEquals("ACTIVE", get("rentals", c).get(0).get("status").asString());
        post(path, admin, Map.of("pointCode", B, "reason", "Принят вручную"));
        var damaged =
                post(
                        "partner/kits/KIT-0013/sanitation",
                        b,
                        Map.of("result", "DAMAGED", "comment", "Скол"));
        assertEquals("REPAIR", damaged.get("status").asString());
    }

    @Test
    void twoPointsOneClient() throws Exception {
        db.update(
                "update kit set point_id=(select id from point where code=?),status='READY' where"
                        + " code='KIT-0045'",
                B);
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var first =
                    pool.submit(
                            () ->
                                    send("POST", "/api/bookings", c, Map.of("pointCode", A), null)
                                            .statusCode());
            var second =
                    pool.submit(
                            () ->
                                    send("POST", "/api/bookings", c, Map.of("pointCode", B), null)
                                            .statusCode());
            assertEquals(Set.of(200, 409), Set.of(first.get(), second.get()));
            assertEquals(
                    1,
                    db.queryForObject(
                            "select count(*) from kit where status='RESERVED'", Integer.class));
        }
    }

    @Test
    void guardRegistration() throws Exception {
        db.update(
                "insert into registration_event(ip) select '127.0.0.1' from generate_series(1,10)");
        try {
            call(
                    429,
                    "POST",
                    "auth/register",
                    null,
                    Map.of(
                            "email",
                            "limit@example.org",
                            "phone",
                            "+72222222222",
                            "adultConfirmed",
                            true,
                            "password",
                            PASSWORD));
        } finally {
            db.update("delete from registration_event");
        }
    }

    @Test
    void adminActsAtSelectedPoint() throws Exception {
        var r = book();
        assertEquals(400, send("POST", "/api/partner/issue", admin, issue(r), null).statusCode());
        assertEquals(200, send("POST", "/api/partner/issue", admin, issue(r), A).statusCode());
        assertEquals(200, send("POST", "/api/partner/return", admin, kit, B).statusCode());
        assertEquals(
                200,
                send(
                                "POST",
                                "/api/partner/kits/KIT-0013/sanitation",
                                admin,
                                Map.of("result", "CLEANED"),
                                B)
                        .statusCode());
    }

    @Test
    void signedInvalidTokens() throws Exception {
        var now = java.time.Instant.now();
        var key = new com.nimbusds.jose.crypto.MACSigner(Base64.getDecoder().decode(KEY));
        for (String invalid :
                List.of("issuer", "audience", "expired", "long", "future", "wrongKey")) {
            var claims =
                    new com.nimbusds.jwt.JWTClaimsSet.Builder()
                            .issuer(invalid.equals("issuer") ? "other" : "dymsher")
                            .audience(invalid.equals("audience") ? "other" : "api")
                            .subject(String.valueOf(partnerId))
                            .claim("ver", 0)
                            .issueTime(
                                    java.util.Date.from(
                                            now.minusSeconds(
                                                    invalid.equals("expired") ? 7200 : 10)))
                            .notBeforeTime(
                                    java.util.Date.from(
                                            now.plusSeconds(invalid.equals("future") ? 180 : -10)))
                            .expirationTime(
                                    java.util.Date.from(
                                            now.plusSeconds(
                                                    invalid.equals("expired")
                                                            ? -3600
                                                            : invalid.equals("long") ? 7200 : 60)))
                            .build();
            var token =
                    new com.nimbusds.jwt.SignedJWT(
                            new com.nimbusds.jose.JWSHeader(com.nimbusds.jose.JWSAlgorithm.HS256),
                            claims);
            token.sign(
                    invalid.equals("wrongKey")
                            ? new com.nimbusds.jose.crypto.MACSigner(
                                    new java.security.SecureRandom().generateSeed(32))
                            : key);
            call(401, "GET", "auth/me", token.serialize(), null);
        }
        assertThrows(IllegalArgumentException.class, () -> new SecurityConfig("AQID"));
    }

    @Test
    void createPartnerAndPreventPrivilegeEscalation() throws Exception {
        var partner =
                post(
                        "admin/partners",
                        admin,
                        Map.of(
                                "email",
                                "staff@demo.dymsher",
                                "password",
                                PASSWORD,
                                "phone",
                                "+77777777777",
                                "partnerPointCode",
                                A,
                                "reason",
                                "Приём"));
        String token = login("staff");
        get("partner/kits", token);
        call(403, "GET", "admin/accounts", token, null);
        post("admin/accounts/" + partner.get("id") + "/block", admin, reason);
        call(401, "GET", "partner/kits", token, null);
        get("admin/accounts/" + clientId, admin);
        get("admin/points", admin);
        get("admin/rentals", admin);
        get("admin/disputes", admin);
        get("points", null);
        get("tariffs", null);
        get("partner/rentals", a);
    }

    @Test
    void priceSnapshotAndIdempotentReturn() throws Exception {
        var r = active();
        db.update("update rental set started_at=now()-interval '61 minutes'");
        db.update("update tariff set hourly_rate=700 where code='TF-BASE'");
        try {
            assertEquals(300, get("rentals/" + r.get("id"), c).get("cost").asInt());
            assertEquals(300, post("partner/return", a, kit).get("cost").asInt());
            call(404, "POST", "partner/return", a, kit);
        } finally {
            db.update("update tariff set hourly_rate=150 where code='TF-BASE'");
        }
    }

    @Test
    void concurrentCodeUse() throws Exception {
        var r = book();
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var one =
                    pool.submit(
                            () ->
                                    send("POST", "/api/partner/issue", a, issue(r), null)
                                            .statusCode());
            var two =
                    pool.submit(
                            () ->
                                    send("POST", "/api/partner/issue", a, issue(r), null)
                                            .statusCode());
            assertEquals(Set.of(200, 404), Set.of(one.get(), two.get()));
        }
    }

    @Test
    void simultaneousReturnAndDeadline() throws Exception {
        active();
        db.update("update rental set started_at=now()-interval '25 hours'");
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var tick = pool.submit(() -> rentals.maintain());
            post("partner/return", b, kit);
            tick.get();
        }
        assertEquals("COMPLETED", get("rentals", c).get(0).get("status").asString());
        assertEquals(500, get("rentals", c).get(0).get("penalty").asInt());
        assertTrue(get("auth/me", c).get("has_debt").asBoolean());
        db.update("update kit set status='READY' where code='KIT-0021'");
        call(409, "POST", "bookings", c, Map.of("pointCode", A));
    }

    @Test
    void queuedIssueMustRecheckExpiry() throws Exception {
        var booking = book();
        try (var conn = java.util.Objects.requireNonNull(db.getDataSource()).getConnection();
                var st = conn.createStatement();
                var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            conn.setAutoCommit(false);
            st.execute("select pg_advisory_xact_lock(740721)");
            var waiting =
                    pool.submit(() -> send("POST", "/api/partner/issue", a, issue(booking), null));
            try {
                long timeout = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5);
                while (db.queryForObject(
                                "select count(*) from pg_locks where locktype='advisory' and"
                                    + " objid=740721 and not granted and database=(select oid from"
                                    + " pg_database where datname=current_database())",
                                Integer.class)
                        == 0) {
                    assertTrue(
                            System.nanoTime() < timeout, "request did not reach transaction lock");
                    Thread.sleep(15);
                }
                st.executeUpdate(
                        "update rental set booking_expires_at=clock_timestamp()-interval '1"
                                + " second'");
            } finally {
                conn.commit();
            }
            assertEquals(404, waiting.get().statusCode());
            assertEquals("BOOKED", db.queryForObject("select status from rental", String.class));
            assertEquals(
                    "RESERVED",
                    db.queryForObject(
                            "select status from kit where code='KIT-0013'", String.class));
        }
    }

    @Test
    void raceReturnAndRollbackForUnexpectedError() throws Exception {
        active();
        db.execute(
                "create function fail_return() returns trigger language plpgsql as 'begin raise"
                        + " exception ''artificial failure''; end'");
        db.execute(
                "create trigger fail_return before update on kit for each row execute function"
                        + " fail_return()");
        try {
            var response = call(500, "POST", "partner/return", b, kit);
            assertTrue(response.hasNonNull("requestId"));
            assertFalse(response.toString().contains("artificial"));
            assertEquals("ACTIVE", get("rentals", c).get(0).get("status").asString());
        } finally {
            db.execute("drop trigger fail_return on kit");
            db.execute("drop function fail_return()");
        }
        post("partner/return", b, kit);
    }

    @Test
    void noCoercionAndNoLeakedDetails() throws Exception {
        var invalid =
                call(
                        400,
                        "POST",
                        "auth/register",
                        null,
                        Map.of(
                                "email",
                                "coerce@example.org",
                                "phone",
                                "+78888888888",
                                "password",
                                PASSWORD,
                                "adultConfirmed",
                                1));
        assertTrue(invalid.hasNonNull("requestId"));
        assertFalse(invalid.toString().contains(PASSWORD));
        assertFalse(invalid.toString().contains("java."));
    }

    @Test
    void differentRolesCannotReuseClientInput() throws Exception {
        var r = book();
        call(403, "POST", "partner/issue", c, issue(r));
        call(
                400,
                "POST",
                "partner/issue",
                a,
                Map.of("bookingCode", issue(r).get("bookingCode"), "pointCode", B));
        assertEquals("BOOKED", get("rentals/" + r.get("id"), c).get("status").asString());
        assertFalse(
                get("admin/audit-events", admin).toString().contains(issue(r).get("bookingCode")));
    }
}
