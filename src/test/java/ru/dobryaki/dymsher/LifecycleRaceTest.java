package ru.dobryaki.dymsher;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;

import java.util.List;

/**
 * T-04 · T-05 · SR-DS-11…13, SR-DS-20 · D-02. Every pair of competing operations runs in both
 * orders. The order is fixed by a row lock on the contested rental: the first operation is
 * started and observed blocked (or finished), only then the second one is started, then the row is
 * released. The harness does not depend on the server-wide advisory lock, so it would also expose
 * a server that serializes nothing and writes transitions by id only.
 *
 * <p>The existing simultaneousReturnAndDeadline test runs the job in a thread and the return in
 * the caller; whichever wins decides the order, so one of the two orders may never be exercised.
 */
@DisplayName("T-04/05 · D-02 · оба порядка конкурирующих переходов")
class LifecycleRaceTest extends ApiTestBase {

    // --------------------------------------------------- issue vs cancel

    @RepeatedTest(3)
    @DisplayName("выдача раньше отмены: аренда активна, отмена 409")
    void issueBeforeCancel() throws Exception {
        Setup s = booked();
        long before = lastAuditId();
        List<Object> r;
        try (var lock = rowLock("rental", s.rental())) {
            r =
                    inOrder(
                            lock,
                            List.of(
                                    () -> issue(s.partner(), code(s.booking())),
                                    () -> cancel(s.client(), s.rental())));
        }
        expect(200, (Resp) r.get(0));
        expect(409, (Resp) r.get(1));
        assertEquals("ACTIVE", rentalStatus(s.rental()));
        assertEquals("IN_RENT", kitStatus(s.kit()));
        assertNull(kitPoint(s.kit()));
        assertEquals(1, auditCount(before, "ISSUE", "RENTAL", s.rental()));
        assertConsistent();
    }

    @RepeatedTest(3)
    @DisplayName("отмена раньше выдачи: бронь отменена, выдача 404, набор готов")
    void cancelBeforeIssue() throws Exception {
        Setup s = booked();
        long before = lastAuditId();
        List<Object> r;
        try (var lock = rowLock("rental", s.rental())) {
            r =
                    inOrder(
                            lock,
                            List.of(
                                    () -> cancel(s.client(), s.rental()),
                                    () -> issue(s.partner(), code(s.booking()))));
        }
        expect(200, (Resp) r.get(0));
        expect(404, (Resp) r.get(1));
        assertEquals("CANCELLED", rentalStatus(s.rental()));
        assertEquals("READY", kitStatus(s.kit()));
        assertEquals(s.point(), kitPoint(s.kit()));
        assertEquals(0, auditCount(before, "ISSUE", "RENTAL", s.rental()));
        assertEquals(1, failures(s.point()), "a code of a cancelled booking counts as wrong");
        assertConsistent();
    }

    // ------------------------------------------- issue vs booking expiry

    @RepeatedTest(3)
    @DisplayName("истёкшая бронь: выдача раньше задачи получает 404, задача отменяет")
    void issueBeforeExpiryJob() throws Exception {
        Setup s = booked();
        db.update(
                "update rental set booking_expires_at=clock_timestamp()-interval '1 minute' where id=?",
                s.rental());
        List<Object> r;
        try (var lock = rowLock("rental", s.rental())) {
            r = inOrder(lock, List.of(() -> issue(s.partner(), code(s.booking())), maintenance()));
        }
        expect(404, (Resp) r.get(0));
        assertEquals("CANCELLED", rentalStatus(s.rental()));
        assertEquals("READY", kitStatus(s.kit()));
        assertConsistent();
    }

    @RepeatedTest(3)
    @DisplayName("истёкшая бронь: задача раньше выдачи, выдача 404")
    void expiryJobBeforeIssue() throws Exception {
        Setup s = booked();
        db.update(
                "update rental set booking_expires_at=clock_timestamp()-interval '1 minute' where id=?",
                s.rental());
        List<Object> r;
        try (var lock = rowLock("rental", s.rental())) {
            r = inOrder(lock, List.of(maintenance(), () -> issue(s.partner(), code(s.booking()))));
        }
        expect(404, (Resp) r.get(1));
        assertEquals("CANCELLED", rentalStatus(s.rental()));
        assertEquals("READY", kitStatus(s.kit()));
        assertNull(db.queryForObject("select started_at from rental where id=?", Object.class, s.rental()));
        assertConsistent();
    }

    // ------------------------------------------- return vs overdue job

    /** Late return of a rental started 25 hours ago: same outcome in both orders. */
    private void assertLateReturnOutcome(Setup s, String returnPoint, Resp returned, long before) {
        var body = expect(200, returned);
        assertEquals(1500, body.get("cost").asInt());
        assertEquals(500, body.get("penalty").asInt(), "late fee, not the loss fee");
        assertTrue(body.get("late").asBoolean());
        var row =
                db.queryForMap(
                        "select r.status,r.cost,r.penalty,p.code as return_point from rental r"
                                + " join point p on p.id=r.return_point_id where r.id=?",
                        s.rental());
        assertEquals("COMPLETED", row.get("status"));
        assertEquals(1500, ((Number) row.get("cost")).intValue());
        assertEquals(500, ((Number) row.get("penalty")).intValue());
        assertEquals(returnPoint, row.get("return_point"));
        assertEquals("NEEDS_SANITATION", kitStatus(s.kit()));
        assertEquals(returnPoint, kitPoint(s.kit()));
        assertTrue(hasDebt(s.client().id()));
        assertEquals(1, auditCount(before, "RETURN", "RENTAL", s.rental()));
        assertConsistent();
    }

    @RepeatedTest(3)
    @DisplayName("возврат раньше задачи просрочки: плата за опоздание, без утери")
    void returnBeforeOverdueJob() throws Exception {
        Setup s = issued();
        String pointB = newPoint();
        Account partnerB = newPartner(pointB);
        startedAgo(s.rental(), "25 hours");
        long before = lastAuditId();
        List<Object> r;
        try (var lock = rowLock("rental", s.rental())) {
            r = inOrder(lock, List.of(() -> giveBack(partnerB, s.kit()), maintenance()));
        }
        assertLateReturnOutcome(s, pointB, (Resp) r.get(0), before);
    }

    @RepeatedTest(3)
    @DisplayName("задача просрочки раньше возврата: тот же итог, штраф за утерю снят")
    void overdueJobBeforeReturn() throws Exception {
        Setup s = issued();
        String pointB = newPoint();
        Account partnerB = newPartner(pointB);
        startedAgo(s.rental(), "25 hours");
        long before = lastAuditId();
        List<Object> r;
        try (var lock = rowLock("rental", s.rental())) {
            r = inOrder(lock, List.of(maintenance(), () -> giveBack(partnerB, s.kit())));
        }
        // The job really ran first: the rental passed through OVERDUE with the loss fee.
        assertEquals(
                1,
                db.queryForObject(
                        "select count(*) from audit_event where id>? and object_type='rental' and object_id=?"
                                + " and details->'after'->>'status'='OVERDUE'",
                        Integer.class,
                        before,
                        s.rental()));
        assertLateReturnOutcome(s, pointB, (Resp) r.get(1), before);
    }

    // ------------------------------------------ booking vs overdue job

    private void assertNoBookingForDebtor(Setup s, String freeKit) {
        assertEquals("OVERDUE", rentalStatus(s.rental()));
        assertEquals("LOST", kitStatus(s.kit()));
        assertTrue(hasDebt(s.client().id()));
        assertEquals(
                0,
                db.queryForObject(
                        "select count(*) from rental where client_id=? and status='BOOKED'",
                        Integer.class,
                        s.client().id()));
        assertEquals("READY", kitStatus(freeKit));
        assertConsistent();
    }

    @RepeatedTest(3)
    @DisplayName("D-02 контрпример: бронь раньше просрочки получает 409")
    void bookingBeforeOverdueJob() throws Exception {
        Setup s = issued();
        String other = newPoint();
        String freeKit = newKit(other, "READY");
        startedAgo(s.rental(), "25 hours");
        List<Object> r;
        try (var lock = rowLock("rental", s.rental())) {
            r =
                    inOrder(
                            lock,
                            List.of(
                                    () ->
                                            send(
                                                    "POST",
                                                    "/api/bookings",
                                                    s.client(),
                                                    java.util.Map.of("pointCode", other)),
                                    maintenance()));
        }
        expect(409, (Resp) r.get(0));
        assertNoBookingForDebtor(s, freeKit);
    }

    @RepeatedTest(3)
    @DisplayName("D-02 контрпример: просрочка раньше брони, должник получает 409")
    void overdueJobBeforeBooking() throws Exception {
        Setup s = issued();
        String other = newPoint();
        String freeKit = newKit(other, "READY");
        startedAgo(s.rental(), "25 hours");
        List<Object> r;
        try (var lock = rowLock("rental", s.rental())) {
            r =
                    inOrder(
                            lock,
                            List.of(
                                    maintenance(),
                                    () ->
                                            send(
                                                    "POST",
                                                    "/api/bookings",
                                                    s.client(),
                                                    java.util.Map.of("pointCode", other))));
        }
        expect(409, (Resp) r.get(1));
        assertNoBookingForDebtor(s, freeKit);
    }

    @RepeatedTest(3)
    @DisplayName("SR-DS-20 · повторная задача после просрочки не начисляет второй штраф")
    void overdueJobIsIdempotentUnderContention() throws Exception {
        Setup s = issued();
        startedAgo(s.rental(), "25 hours");
        long before = lastAuditId();
        try (var lock = rowLock("rental", s.rental())) {
            inOrder(lock, List.of(maintenance(), maintenance()));
        }
        assertEquals(
                10000,
                db.queryForObject("select penalty from rental where id=?", Integer.class, s.rental()));
        assertEquals(
                1,
                db.queryForObject(
                        "select count(*) from audit_event where id>? and object_type='rental' and object_id=?",
                        Integer.class,
                        before,
                        s.rental()),
                "exactly one transition of the rental");
        assertConsistent();
    }
}
