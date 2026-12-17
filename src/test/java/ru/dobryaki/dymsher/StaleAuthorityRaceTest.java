package ru.dobryaki.dymsher;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;

import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * T-07 · SR-DS-02, SR-DS-16 · D-01. The partner request is already authenticated and waits for
 * the server lock when its point binding or its account status changes in another transaction.
 *
 * <p>The existing reassignmentAndRevocation test changes the binding first and only then sends a
 * new request. Such a request reads fresh data no matter where the server reads it: in the
 * security filter, before the lock, or after it. The test would stay green if the server cached
 * the binding in the authentication or read it before waiting. Here the authority check has to
 * happen after the wait.
 */
@DisplayName("T-07 · SR-DS-02/16 · D-01 · смена полномочий во время ожидания запроса")
class StaleAuthorityRaceTest extends ApiTestBase {

    record Network(String pointA, String pointB, String kitA, String kitB,
            Account partner, JsonNode bookingA, JsonNode bookingB) {}

    Network network() throws Exception {
        String pointA = newPoint(), pointB = newPoint();
        String kitA = newKit(pointA, "READY"), kitB = newKit(pointB, "READY");
        Account partner = newPartner(pointA);
        return new Network(pointA, pointB, kitA, kitB, partner,
                book(newClient(), pointA), book(newClient(), pointB));
    }

    void assertUntouched(Network n) {
        assertEquals("BOOKED", rentalStatus(n.bookingA().get("id").asLong()));
        assertEquals("RESERVED", kitStatus(n.kitA()));
        assertEquals(n.pointA(), kitPoint(n.kitA()));
        assertEquals("BOOKED", rentalStatus(n.bookingB().get("id").asLong()));
        assertEquals("RESERVED", kitStatus(n.kitB()));
    }

    void commitSeparately(String sql, Object... args) throws Exception {
        try (var conn = TestDatabase.connect(schema);
                var st = conn.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) st.setObject(i + 1, args[i]);
            assertEquals(1, st.executeUpdate());
        }
    }

    @RepeatedTest(3)
    @DisplayName("перепривязка, зафиксированная во время ожидания, лишает выдачи в старой точке")
    void reassignmentCommittedWhileIssueWaits() throws Exception {
        Network n = network();
        Resp stale;
        try (var lock = serverLock();
                var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var waiting = pool.submit(() -> issue(n.partner(), code(n.bookingA())));
            lock.awaitBlocked(1);
            commitSeparately(
                    "update app_user set partner_point_id=? where id=?", pointId(n.pointB()), n.partner().id());
            lock.release();
            stale = waiting.get(30, SECONDS);
        }
        expect(404, stale);
        assertUntouched(n);
        // The rejected attempt is counted at the partner's current point.
        assertEquals(1, failures(n.pointB()));
        assertEquals(0, failures(n.pointA()));

        // The same token is valid for the new point: the allowed scenario still works.
        expect(200, issue(n.partner(), code(n.bookingB())));
        assertEquals("ACTIVE", rentalStatus(n.bookingB().get("id").asLong()));
        // A partner who still belongs to A serves the first booking.
        expect(200, issue(newPartner(n.pointA()), code(n.bookingA())));
        assertConsistent();
    }

    @RepeatedTest(3)
    @DisplayName("блокировка, зафиксированная во время ожидания, отклоняет выдачу")
    void blockCommittedWhileIssueWaits() throws Exception {
        Network n = network();
        Resp stale;
        try (var lock = serverLock();
                var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var waiting = pool.submit(() -> issue(n.partner(), code(n.bookingA())));
            lock.awaitBlocked(1);
            commitSeparately(
                    "update app_user set status='BLOCKED',token_version=token_version+1 where id=?",
                    n.partner().id());
            lock.release();
            stale = waiting.get(30, SECONDS);
        }
        // Fail closed. D-01 promises 401 for a blocked account; an in-flight request gets 404
        // because the account lookup after the lock finds nothing (see KnownDefectsTest).
        expect(404, stale);
        assertUntouched(n);
        expect(401, send("GET", "/api/partner/kits", n.partner(), null));
        expect(200, issue(newPartner(n.pointA()), code(n.bookingA())));
        assertConsistent();
    }

    @RepeatedTest(3)
    @DisplayName("через API: перепривязка в очереди раньше выдачи")
    void adminReassignmentQueuedAheadOfIssue() throws Exception {
        Network n = network();
        Account admin = newAdmin();
        List<Object> r;
        try (var lock = serverLock()) {
            r =
                    inOrder(
                            lock,
                            List.of(
                                    () ->
                                            send(
                                                    "PUT",
                                                    "/api/admin/partners/" + n.partner().id() + "/point",
                                                    admin,
                                                    Map.of("pointCode", n.pointB(), "reason", "Перевод")),
                                    () -> issue(n.partner(), code(n.bookingA()))));
        }
        expect(200, (Resp) r.get(0));
        expect(404, (Resp) r.get(1));
        assertUntouched(n);
        expect(200, issue(n.partner(), code(n.bookingB())));
        assertConsistent();
    }

    @RepeatedTest(3)
    @DisplayName("через API: блокировка в очереди раньше выдачи")
    void adminBlockQueuedAheadOfIssue() throws Exception {
        Network n = network();
        Account admin = newAdmin();
        List<Object> r;
        try (var lock = serverLock()) {
            r =
                    inOrder(
                            lock,
                            List.of(
                                    () ->
                                            send(
                                                    "POST",
                                                    "/api/admin/accounts/" + n.partner().id() + "/block",
                                                    admin,
                                                    Map.of("reason", "Увольнение")),
                                    () -> issue(n.partner(), code(n.bookingA()))));
        }
        expect(200, (Resp) r.get(0));
        expect(404, (Resp) r.get(1));
        assertUntouched(n);
        expect(401, send("GET", "/api/partner/kits", n.partner(), null));
        assertConsistent();
    }
}
