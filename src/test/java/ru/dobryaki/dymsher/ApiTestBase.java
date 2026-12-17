package ru.dobryaki.dymsher;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.*;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.lang.reflect.Proxy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

/**
 * Shared fixtures for the EK3 test classes.
 *
 * <p>All subclasses with the same Spring configuration share one context and one schema. Tests
 * never rely on demo data or on the order of methods: every test creates its own points, kits and
 * accounts. The background task is not scheduled; tests call {@link Rentals#maintain()} at the
 * moment the scenario requires.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.profiles.active=dev", "server.address=127.0.0.1"})
@Import(ApiTestBase.Infrastructure.class)
abstract class ApiTestBase {
    static final String KEY =
            Base64.getEncoder().encodeToString(new SecureRandom().generateSeed(32));
    static final String PASSWORD = "Pw-" + UUID.randomUUID();
    static final int SERVER_LOCK = 740721;

    private static final AtomicInteger SEQUENCE = new AtomicInteger(1000);
    private static final AtomicInteger KITS = new AtomicInteger(100);
    private static volatile String passwordHash;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        String schema = TestDatabase.createSchema();
        registry.add("spring.datasource.url", () -> TestDatabase.url() + "?currentSchema=" + schema);
        registry.add("spring.datasource.username", TestDatabase::user);
        registry.add("spring.datasource.password", TestDatabase::password);
        registry.add("JWT_SECRET", () -> KEY);
        registry.add("DEMO_PASSWORD", () -> PASSWORD);
        registry.add("dymsher.test.schema", () -> schema);
    }

    /** Keeps the scheduled maintenance out of controlled scenarios. */
    @TestConfiguration(proxyBeanMethods = false)
    static class Infrastructure {
        @Bean
        TaskScheduler taskScheduler() {
            return (TaskScheduler)
                    Proxy.newProxyInstance(
                            TaskScheduler.class.getClassLoader(),
                            new Class<?>[] {TaskScheduler.class},
                            (proxy, method, args) ->
                                    switch (method.getName()) {
                                        case "getClock" -> Clock.systemDefaultZone();
                                        case "toString" -> "disabled test scheduler";
                                        case "hashCode" -> System.identityHashCode(proxy);
                                        case "equals" -> proxy == args[0];
                                        default ->
                                                method.getReturnType() == ScheduledFuture.class
                                                        ? new IdleFuture()
                                                        : null;
                                    });
        }
    }

    static final class IdleFuture implements ScheduledFuture<Object> {
        @Override
        public long getDelay(TimeUnit unit) {
            return 0;
        }

        @Override
        public int compareTo(Delayed other) {
            return 0;
        }

        @Override
        public boolean cancel(boolean interrupt) {
            return true;
        }

        @Override
        public boolean isCancelled() {
            return true;
        }

        @Override
        public boolean isDone() {
            return true;
        }

        @Override
        public Object get() {
            return null;
        }

        @Override
        public Object get(long timeout, TimeUnit unit) {
            return null;
        }
    }

    @LocalServerPort int port;
    @Autowired JdbcTemplate db;
    @Autowired Rentals rentals;
    @Autowired BCryptPasswordEncoder passwords;

    @Value("${dymsher.test.schema}")
    String schema;

    final ObjectMapper json = new ObjectMapper();
    final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    // ---------------------------------------------------------------- HTTP

    record Resp(int status, JsonNode body, String requestId, String raw) {}

    record Account(long id, String email, String phone, String token) {}

    Resp send(String method, String path, String token, Object body, Map<String, String> headers)
            throws Exception {
        var request =
                HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                        .timeout(Duration.ofSeconds(60))
                        .header("Content-Type", "application/json");
        if (token != null) request.header("Authorization", "Bearer " + token);
        headers.forEach(request::header);
        String payload =
                body == null ? null : body instanceof String s ? s : json.writeValueAsString(body);
        var response =
                http.send(
                        request.method(
                                        method,
                                        payload == null
                                                ? HttpRequest.BodyPublishers.noBody()
                                                : HttpRequest.BodyPublishers.ofString(payload))
                                .build(),
                        HttpResponse.BodyHandlers.ofString());
        JsonNode parsed = null;
        try {
            if (!response.body().isBlank()) parsed = json.readTree(response.body());
        } catch (RuntimeException notJson) {
            // Swagger UI and other non-JSON replies keep only the raw body.
        }
        return new Resp(
                response.statusCode(),
                parsed,
                response.headers().firstValue("X-Request-ID").orElse(null),
                response.body());
    }

    Resp send(String method, String path, Account who, Object body) throws Exception {
        return send(method, path, who == null ? null : who.token(), body, Map.of());
    }

    static JsonNode expect(int status, Resp r) {
        assertEquals(status, r.status(), r.raw());
        return r.body();
    }

    // ------------------------------------------------------------ fixtures

    String newPoint() {
        String code = "PT-" + String.format("%04d", SEQUENCE.incrementAndGet() % 10000);
        db.update("insert into point(code,name,address) values(?,?,?)", code, "Тест " + code, "ул. Тестовая");
        return code;
    }

    long pointId(String code) {
        return db.queryForObject("select id from point where code=?", Long.class, code);
    }

    String newKit(String pointCode, String status) {
        int body = KITS.incrementAndGet();
        assertTrue(body < 1000, "kit code space exhausted");
        String code = kitCode(body);
        db.update(
                "insert into kit(code,point_id,status) values(?,(select id from point where code=?),?)",
                code,
                pointCode,
                status);
        return code;
    }

    /** Independent implementation of the Damm check digit used by SR-DS-23. */
    static String kitCode(int body) {
        String digits = String.format("%03d", body);
        int state = 0;
        for (char ch : digits.toCharArray()) state = DAMM[state][ch - '0'];
        return "KIT-" + digits + state;
    }

    static final int[][] DAMM = {
        {0, 3, 1, 7, 5, 9, 8, 6, 4, 2},
        {7, 0, 9, 2, 1, 5, 4, 8, 6, 3},
        {4, 2, 0, 6, 8, 7, 1, 3, 5, 9},
        {1, 7, 5, 0, 9, 8, 3, 4, 2, 6},
        {6, 1, 2, 3, 0, 4, 5, 9, 7, 8},
        {3, 6, 7, 4, 2, 0, 9, 5, 8, 1},
        {5, 8, 6, 9, 7, 2, 0, 1, 3, 4},
        {8, 9, 4, 5, 3, 6, 2, 0, 1, 7},
        {9, 4, 3, 8, 6, 1, 7, 2, 0, 5},
        {2, 5, 8, 1, 4, 3, 6, 7, 9, 0}
    };

    private String hash() {
        if (passwordHash == null) passwordHash = passwords.encode(PASSWORD);
        return passwordHash;
    }

    /** Inserts an account directly, so fixtures do not consume the registration limit. */
    Account insertUser(String role, String pointCode) {
        int n = SEQUENCE.incrementAndGet();
        String email =
                role.toLowerCase(Locale.ROOT)
                        + n
                        + "-"
                        + UUID.randomUUID().toString().substring(0, 6)
                        + "@test.dymsher";
        String phone = "+7999" + String.format("%07d", n);
        long id =
                db.queryForObject(
                        "insert into app_user(email,phone,password_hash,role,partner_point_id,adult_confirmed)"
                                + " values(?,?,?,?,(select id from point where code=?),true) returning id",
                        Long.class,
                        email,
                        phone,
                        hash(),
                        role,
                        pointCode);
        return new Account(id, email, phone, null);
    }

    Resp login(String email, String password) throws Exception {
        return send("POST", "/api/auth/login", (String) null, Map.of("email", email, "password", password), Map.of());
    }

    Account signIn(Account account) throws Exception {
        String token = expect(200, login(account.email(), PASSWORD)).get("accessToken").asString();
        return new Account(account.id(), account.email(), account.phone(), token);
    }

    Account newClient() throws Exception {
        return signIn(insertUser("CLIENT", null));
    }

    Account newPartner(String pointCode) throws Exception {
        return signIn(insertUser("PARTNER", pointCode));
    }

    Account newAdmin() throws Exception {
        return signIn(insertUser("ADMIN", null));
    }

    // ------------------------------------------------------- domain calls

    JsonNode book(Account client, String pointCode) throws Exception {
        return expect(200, send("POST", "/api/bookings", client, Map.of("pointCode", pointCode)));
    }

    static String code(JsonNode booking) {
        return booking.get("booking_code").asString();
    }

    Resp issue(Account partner, String bookingCode) throws Exception {
        return send("POST", "/api/partner/issue", partner, Map.of("bookingCode", bookingCode));
    }

    Resp giveBack(Account partner, String kitCode) throws Exception {
        return send("POST", "/api/partner/return", partner, Map.of("kitCode", kitCode));
    }

    Resp cancel(Account client, long rental) throws Exception {
        return send("POST", "/api/bookings/" + rental + "/cancel", client, null);
    }

    Resp sanitize(Account partner, String kitCode, String result, String comment)
            throws Exception {
        var body = new HashMap<String, Object>();
        body.put("result", result);
        if (comment != null) body.put("comment", comment);
        return send("POST", "/api/partner/kits/" + kitCode + "/sanitation", partner, body);
    }

    /** One point with one ready kit, its partner and a client with a booking there. */
    record Setup(String point, String kit, Account client, Account partner, JsonNode booking, long rental) {}

    Setup booked() throws Exception {
        String point = newPoint();
        String kit = newKit(point, "READY");
        Account partner = newPartner(point);
        Account client = newClient();
        JsonNode booking = book(client, point);
        assertEquals(kit, booking.get("kit_code").asString());
        return new Setup(point, kit, client, partner, booking, booking.get("id").asLong());
    }

    Setup issued() throws Exception {
        Setup s = booked();
        expect(200, issue(s.partner(), code(s.booking())));
        return s;
    }

    void startedAgo(long rental, String interval) {
        db.update("update rental set started_at=clock_timestamp()-?::interval where id=?", interval, rental);
    }

    // ---------------------------------------------------------- DB state

    String rentalStatus(long rental) {
        return db.queryForObject("select status from rental where id=?", String.class, rental);
    }

    String kitStatus(String kit) {
        return db.queryForObject("select status from kit where code=?", String.class, kit);
    }

    String kitPoint(String kit) {
        return db.queryForObject(
                "select p.code from kit k left join point p on p.id=k.point_id where k.code=?",
                String.class,
                kit);
    }

    boolean hasDebt(long account) {
        return db.queryForObject("select has_debt from app_user where id=?", Boolean.class, account);
    }

    int failures(String pointCode) {
        return db.queryForObject(
                "select coalesce((select failures from point_code_guard g join point p on p.id=g.point_id where p.code=?),0)",
                Integer.class,
                pointCode);
    }

    long lastAuditId() {
        return db.queryForObject("select coalesce(max(id),0) from audit_event", Long.class);
    }

    int auditCount(long after, String action, String type, long object) {
        return db.queryForObject(
                "select count(*) from audit_event where id>? and action=? and object_type=? and object_id=?",
                Integer.class,
                after,
                action,
                type,
                object);
    }

    /**
     * Global invariants of SR-DS-11…13 and D-02: every kit status matches the open rental that
     * holds it, completed rentals never keep a loss fee, an overdue rental always carries the debt.
     */
    void assertConsistent() {
        assertEquals(
                List.of(),
                db.queryForList(
                        """
select k.code||':'||k.status||':'||coalesce(string_agg(r.status,','),'-') from kit k
left join rental r on r.kit_id=k.id and r.status in ('BOOKED','ACTIVE','OVERDUE')
group by k.id,k.code,k.status
having not ((k.status='RESERVED' and count(r.id)=1 and bool_and(r.status='BOOKED'))
 or (k.status='IN_RENT' and count(r.id)=1 and bool_and(r.status='ACTIVE'))
 or (k.status='LOST' and count(r.id)=1 and bool_and(r.status='OVERDUE'))
 or (k.status in ('READY','NEEDS_SANITATION','REPAIR') and count(r.id)=0))
""",
                        String.class),
                "kit and rental states disagree");
        assertEquals(
                List.of(),
                db.queryForList(
                        "select id from rental where status='COMPLETED' and (cost is null or cost>cost_cap"
                                + " or penalty not in (0,late_return_fee))",
                        Long.class),
                "completed rental with an impossible charge");
        assertEquals(
                List.of(),
                db.queryForList(
                        "select distinct r.client_id from rental r join app_user u on u.id=r.client_id"
                                + " where r.status='OVERDUE' and not u.has_debt",
                        Long.class),
                "overdue rental without debt");
    }

    static void eventually(BooleanSupplier condition, String message) throws InterruptedException {
        long deadline = System.nanoTime() + SECONDS.toNanos(10);
        while (!condition.getAsBoolean()) {
            assertTrue(System.nanoTime() < deadline, message);
            Thread.sleep(20);
        }
    }

    // ----------------------------------------------------- order control

    /**
     * Holds a lock in its own transaction and observes which other sessions of this database wait
     * for a lock. The observer uses a separate auto-commit connection, so every poll sees the
     * current state of pg_locks.
     */
    final class LockHolder implements AutoCloseable {
        private final Connection holder;
        private final Connection observer;
        private final int holderPid;
        private boolean released;

        LockHolder(String sql, Object... args) throws SQLException {
            holder = TestDatabase.connect(schema);
            observer = TestDatabase.connect(schema);
            holder.setAutoCommit(false);
            try (var st = holder.prepareStatement(sql)) {
                for (int i = 0; i < args.length; i++) st.setObject(i + 1, args[i]);
                st.execute();
            }
            try (var st = holder.createStatement();
                    var rs = st.executeQuery("select pg_backend_pid()")) {
                rs.next();
                holderPid = rs.getInt(1);
            }
        }

        Connection connection() {
            return holder;
        }

        int blocked() throws SQLException {
            try (var st =
                            observer.prepareStatement(
                                    "select count(distinct l.pid) from pg_locks l join pg_stat_activity a on a.pid=l.pid"
                                            + " where not l.granted and a.datname=current_database()"
                                            + " and l.pid<>? and l.pid<>pg_backend_pid()");
                    ) {
                st.setInt(1, holderPid);
                try (var rs = st.executeQuery()) {
                    rs.next();
                    return rs.getInt(1);
                }
            }
        }

        void awaitBlocked(int sessions) throws Exception {
            long deadline = System.nanoTime() + SECONDS.toNanos(10);
            while (blocked() < sessions) {
                assertTrue(System.nanoTime() < deadline, "request did not reach the lock");
                Thread.sleep(10);
            }
        }

        void release() throws SQLException {
            holder.commit();
            released = true;
        }

        @Override
        public void close() throws SQLException {
            try {
                if (!released) holder.rollback();
            } finally {
                holder.close();
                observer.close();
            }
        }
    }

    /** The lock that serializes every state change on the server (Store.lock). */
    LockHolder serverLock() throws SQLException {
        return new LockHolder("select pg_advisory_xact_lock(?)", (long) SERVER_LOCK);
    }

    /** A row lock that every competing operation in the scenario has to pass. */
    LockHolder rowLock(String table, long id) throws SQLException {
        return new LockHolder("select 1 from " + table + " where id=? for update", id);
    }

    /**
     * Starts the steps one after another. Each next step starts only when the previous ones are
     * either blocked behind a lock or already finished. Then the holder is released, so the steps
     * reach the contested data in exactly this order.
     */
    List<Object> inOrder(LockHolder holder, List<Callable<?>> steps) throws Exception {
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> started = new ArrayList<>();
            for (var step : steps) {
                started.add(pool.submit(step));
                long deadline = System.nanoTime() + SECONDS.toNanos(10);
                while (holder.blocked() + started.stream().filter(Future::isDone).count()
                        < started.size()) {
                    assertTrue(
                            System.nanoTime() < deadline,
                            "step " + started.size() + " neither finished nor reached a lock");
                    Thread.sleep(10);
                }
            }
            holder.release();
            List<Object> results = new ArrayList<>();
            for (var future : started) results.add(future.get(30, SECONDS));
            return results;
        }
    }

    Callable<Object> maintenance() {
        return () -> {
            rentals.maintain();
            return "maintained";
        };
    }
}
