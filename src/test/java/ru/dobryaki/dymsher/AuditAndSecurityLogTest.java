package ru.dobryaki.dymsher;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataAccessException;

import tools.jackson.databind.JsonNode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.*;

/**
 * SR-DS-18, SR-DS-21. Login events and the WARN on the tenth denial (SR-DS-19) are covered by
 * ServerTest.securityLogAttributionAndWarning since 51fd698 and are not repeated here.
 */
@ExtendWith(OutputCaptureExtension.class)
@DisplayName("SR-DS-18/19/21 · журналы аудита и безопасности")
class AuditAndSecurityLogTest extends ApiTestBase {

    Map<String, Object> securityEvent(String requestId) throws InterruptedException {
        eventually(
                () ->
                        db.queryForObject(
                                        "select count(*) from security_event where request_id=?::uuid",
                                        Integer.class,
                                        requestId)
                                == 1,
                "security event " + requestId + " is stored");
        return db.queryForMap(
                "select actor,ip,endpoint,status,at_time from security_event where request_id=?::uuid",
                requestId);
    }

    @Test
    @DisplayName("SR-DS-18 · блокировка: причина обязательна, аудит с исполнителем и снимками")
    void adminOperationIsAuditedWithReasonAndSnapshots() throws Exception {
        Account admin = newAdmin();
        Account target = newClient();
        long before = lastAuditId();

        expect(400, send("POST", "/api/admin/accounts/" + target.id() + "/block", admin, Map.of()));
        assertEquals("ACTIVE", db.queryForObject("select status from app_user where id=?", String.class, target.id()));
        expect(200, send("GET", "/api/auth/me", target, null));
        assertEquals(
                0,
                db.queryForObject(
                        "select count(*) from audit_event where id>? and object_id=?",
                        Integer.class,
                        before,
                        target.id()),
                "a rejected operation leaves no audit trace");

        expect(200, send("POST", "/api/admin/accounts/" + target.id() + "/block", admin, Map.of("reason", "Проверка аудита")));
        var rows =
                db.queryForList(
                        "select occurred_at,actor_id,action,object_type,object_id,reason,details::text as details"
                                + " from audit_event where id>? and object_id=? order by id",
                        before,
                        target.id());
        var app = rows.stream().filter(r -> "block".equals(r.get("action"))).findFirst().orElseThrow();
        assertEquals(admin.id(), ((Number) app.get("actor_id")).longValue());
        assertEquals("ACCOUNT", app.get("object_type"));
        assertEquals("Проверка аудита", app.get("reason"));
        var change =
                rows.stream()
                        .filter(r -> "UPDATE".equals(r.get("action")) && "app_user".equals(r.get("object_type")))
                        .findFirst()
                        .orElseThrow();
        assertEquals(admin.id(), ((Number) change.get("actor_id")).longValue());
        JsonNode details = json.readTree((String) change.get("details"));
        assertEquals("ACTIVE", details.path("before").path("status").asString());
        assertEquals("BLOCKED", details.path("after").path("status").asString());
        for (String hidden : List.of("email", "phone", "password_hash", "token_version"))
            assertFalse(details.path("after").has(hidden), hidden);
        String text = (String) change.get("details");
        assertFalse(text.contains(target.email()) || text.contains(target.phone()));
        assertEquals(app.get("occurred_at"), change.get("occurred_at"), "one transaction, one time");

        String visible = expect(200, send("GET", "/api/admin/audit-events", admin, null)).toString();
        assertTrue(visible.contains("Проверка аудита"));
        expect(401, send("GET", "/api/auth/me", target, null));
    }

    @Test
    @DisplayName("SR-DS-18 · выдача и возврат партнёров в аудите без кода брони")
    void partnerIssueAndReturnAreAudited() throws Exception {
        Setup s = booked();
        String pointB = newPoint();
        Account partnerB = newPartner(pointB);
        long before = lastAuditId();
        expect(200, issue(s.partner(), code(s.booking())));
        expect(200, giveBack(partnerB, s.kit()));

        assertEquals(
                s.partner().id(),
                db.queryForObject(
                        "select actor_id from audit_event where id>? and action='ISSUE' and object_id=?",
                        Long.class,
                        before,
                        s.rental()));
        assertEquals(
                partnerB.id(),
                db.queryForObject(
                        "select actor_id from audit_event where id>? and action='RETURN' and object_id=?",
                        Long.class,
                        before,
                        s.rental()));
        var transitions =
                db.queryForList(
                        "select actor_id,details->'before'->>'status' as before,details->'after'->>'status' as after"
                                + " from audit_event where id>? and object_type='rental' and object_id=? order by id",
                        before,
                        s.rental());
        assertEquals(2, transitions.size());
        assertEquals(List.of("BOOKED", "ACTIVE"), List.of(transitions.get(0).get("before"), transitions.get(0).get("after")));
        assertEquals(List.of("ACTIVE", "COMPLETED"), List.of(transitions.get(1).get("before"), transitions.get(1).get("after")));
        assertEquals(s.partner().id(), ((Number) transitions.get(0).get("actor_id")).longValue());
        assertEquals(partnerB.id(), ((Number) transitions.get(1).get("actor_id")).longValue());
        String all =
                db.queryForObject(
                        "select string_agg(a::text,'|') from audit_event a where id>?", String.class, before);
        assertFalse(all.contains(code(s.booking())), "booking code in audit");
        assertFalse(all.contains("booking_code"), "booking code column in audit");
    }

    @Test
    @DisplayName("SR-DS-18 · UPDATE, DELETE и TRUNCATE аудита отклоняются, запись не меняется")
    void auditCannotBeChanged() throws Exception {
        Setup s = issued();
        long id = lastAuditId();
        var original = db.queryForMap("select * from audit_event where id=?", id);
        long count = db.queryForObject("select count(*) from audit_event", Long.class);
        for (String sql :
                List.of(
                        "update audit_event set reason='x' where id=" + id,
                        "delete from audit_event where id=" + id,
                        "truncate audit_event")) {
            var error = assertThrows(DataAccessException.class, () -> db.execute(sql), sql);
            assertTrue(String.valueOf(error.getMostSpecificCause().getMessage()).contains("immutable audit"), sql);
        }
        assertEquals(original, db.queryForMap("select * from audit_event where id=?", id));
        assertEquals(count, db.queryForObject("select count(*) from audit_event", Long.class));
        assertEquals("ACTIVE", rentalStatus(s.rental()));
    }

    @Test
    @DisplayName("SR-DS-18 · роль приложения из ops/runtime-grants.sql не меняет аудит и схему")
    void runtimeRoleCannotAlterAudit() throws Exception {
        assumeTrue(
                db.queryForObject(
                        "select rolsuper or rolcreaterole from pg_roles where rolname=current_user",
                        Boolean.class),
                "the test database role cannot create roles");
        String role = "rt_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        String grants =
                Files.readString(Path.of("ops/runtime-grants.sql"))
                        .replace("SCHEMA public", "SCHEMA " + schema)
                        .replace("dymsher_runtime", role);
        try (var conn = TestDatabase.connect(schema);
                var st = conn.createStatement()) {
            st.execute("create role " + role + " nologin");
            try {
                st.execute("grant " + role + " to current_user");
                for (String statement : grants.split(";")) {
                    String sql = statement.lines().filter(l -> !l.strip().startsWith("--")).reduce("", (a, b) -> a + "\n" + b).strip();
                    if (!sql.isEmpty()) st.execute(sql);
                }
                conn.setAutoCommit(false);
                st.execute("set local role " + role);
                st.execute("insert into audit_event(action,object_type,object_id) values('TEST','TEST',0)");
                for (String sql :
                        List.of(
                                "update audit_event set reason='x'",
                                "delete from audit_event",
                                "truncate audit_event",
                                "create table runtime_probe(id int)",
                                "drop trigger guard_audit on audit_event")) {
                    st.execute("savepoint probe");
                    var error = assertThrows(SQLException.class, () -> st.execute(sql), sql);
                    assertEquals("42501", error.getSQLState(), sql + ": " + error.getMessage());
                    st.execute("rollback to savepoint probe");
                }
                conn.rollback();
                conn.setAutoCommit(true);
            } finally {
                conn.setAutoCommit(true);
                st.execute("reset role");
                st.execute("revoke all on all tables in schema " + schema + " from " + role);
                st.execute("revoke all on all sequences in schema " + schema + " from " + role);
                st.execute("revoke all on schema " + schema + " from " + role);
                st.execute("drop role " + role);
            }
        }
    }

    @Test
    @DisplayName("SR-DS-21 · requestId в теле ошибки совпадает с X-Request-ID и журналом")
    void errorBodiesCarryTheResponseRequestId(CapturedOutput output) throws Exception {
        Setup s = issued();
        Account admin = newAdmin();
        String emptyPoint = newPoint();
        String lockedPoint = newPoint();
        Account lockedPartner = newPartner(lockedPoint);
        db.update(
                "insert into point_code_guard(point_id,failures,window_start,locked_until)"
                        + " values(?,5,now(),now()+interval '10 minutes')",
                pointId(lockedPoint));
        long kitId = db.queryForObject("select id from kit where code=?", Long.class, s.kit());
        String fn = "t_fail_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);

        var cases = new LinkedHashMap<Integer, Resp>();
        cases.put(400, send("POST", "/api/bookings", s.client(), "{"));
        cases.put(401, send("GET", "/api/rentals", null, null));
        cases.put(403, send("GET", "/api/admin/accounts", s.client(), null));
        cases.put(404, send("GET", "/api/rentals/999999999", s.client(), null));
        cases.put(405, send("DELETE", "/api/points", null, null));
        cases.put(409, send("POST", "/api/bookings", newClient(), Map.of("pointCode", emptyPoint)));
        cases.put(429, issue(lockedPartner, "ABCDEF"));
        db.execute("create function " + fn + "() returns trigger language plpgsql as 'begin raise exception ''artificial failure''; end'");
        db.execute("create trigger " + fn + " before update on kit for each row when (old.id=" + kitId + ") execute function " + fn + "()");
        try {
            cases.put(500, giveBack(s.partner(), s.kit()));
        } finally {
            db.execute("drop trigger " + fn + " on kit");
            db.execute("drop function " + fn + "()");
        }

        for (var entry : cases.entrySet()) {
            Resp r = entry.getValue();
            String label = entry.getKey() + " " + r.raw();
            assertEquals(entry.getKey(), r.status(), label);
            assertNotNull(r.requestId(), label);
            assertEquals(r.requestId(), r.body().path("requestId").asString(), label);
            assertEquals(Set.of("code", "message", "requestId"), r.body().properties().stream().map(Map.Entry::getKey).collect(java.util.stream.Collectors.toSet()), label);
            for (String leak : List.of("org.springframework", "at com.", "at ru.", "java.", "SQL", "Exception", "artificial"))
                assertFalse(r.raw().contains(leak), label);
        }
        for (int status : List.of(401, 403, 404, 429))
            assertEquals(status, securityEvent(cases.get(status).requestId()).get("status"));
        assertTrue(
                output.getAll().contains("request=" + cases.get(500).requestId() + " error="),
                "the failure is logged under the same request id");
        // SR-DS-20: the failing return was rolled back and can be repeated.
        assertEquals("ACTIVE", rentalStatus(s.rental()));
        expect(200, giveBack(s.partner(), s.kit()));
    }

    @Test
    @DisplayName("SR-DS-21 · сбой проверки привязки партнёра: обобщённый 500, бронь не изменилась")
    void bindingCheckFailureFailsClosed(CapturedOutput output) throws Exception {
        Setup s = booked();
        long before = lastAuditId();
        Resp failed;
        db.execute("alter table point rename column active to active_unavailable");
        try {
            failed = issue(s.partner(), code(s.booking()));
        } finally {
            db.execute("alter table point rename column active_unavailable to active");
        }
        expect(500, failed);
        assertEquals("INTERNAL_ERROR", failed.body().path("code").asString());
        assertFalse(failed.raw().contains("active_unavailable") || failed.raw().contains("SQL"));
        assertTrue(output.getAll().contains("request=" + failed.requestId() + " error="));
        assertEquals("BOOKED", rentalStatus(s.rental()));
        assertEquals("RESERVED", kitStatus(s.kit()));
        assertEquals(0, failures(s.point()), "the failed check is rolled back, not counted");
        assertEquals(0, auditCount(before, "ISSUE", "RENTAL", s.rental()));
        expect(200, issue(s.partner(), code(s.booking())));
    }
}
