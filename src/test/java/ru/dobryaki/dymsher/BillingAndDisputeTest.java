package ru.dobryaki.dymsher;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import tools.jackson.databind.JsonNode;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Stream;

/**
 * SR-DS-13, SR-DS-20 and the money rules of D-02: tariff boundaries, disputes, corrections of a
 * closed rental, damage and repeated sanitation. Time is moved in the database, never waited for.
 * TF-BASE: 150 per started hour, cap 1500, 24 hours, late fee 500, loss fee 10000.
 */
@DisplayName("SR-DS-13/20 · расчёты, споры и санитарный цикл")
class BillingAndDisputeTest extends ApiTestBase {

    static Stream<Arguments> partnerReturns() {
        return Stream.of(
                arguments("сразу после выдачи", "0 seconds", 150, 0, false),
                arguments("59 мин 50 с", "59 minutes 50 seconds", 150, 0, false),
                arguments("60 мин 10 с", "60 minutes 10 seconds", 300, 0, false),
                arguments("8 ч 59 мин 50 с", "8 hours 59 minutes 50 seconds", 1350, 0, false),
                arguments("9 ч 0 мин 10 с", "9 hours 10 seconds", 1500, 0, false),
                arguments("10 ч 0 мин 10 с", "10 hours 10 seconds", 1500, 0, false),
                arguments("23 ч 59 мин 50 с", "23 hours 59 minutes 50 seconds", 1500, 0, false),
                arguments("24 ч 0 мин 10 с", "24 hours 10 seconds", 1500, 500, true));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("partnerReturns")
    @DisplayName("возврат партнёром: начатый час, лимит стоимости и опоздание")
    void partnerReturnBoundaries(String label, String elapsed, int cost, int penalty, boolean late)
            throws Exception {
        Setup s = issued();
        startedAgo(s.rental(), elapsed);
        JsonNode r = expect(200, giveBack(s.partner(), s.kit()));
        assertEquals(cost, r.get("cost").asInt(), label);
        assertEquals(penalty, r.get("penalty").asInt(), label);
        assertEquals(late, r.get("late").asBoolean(), label);
        var row = db.queryForMap("select status,cost,penalty from rental where id=?", s.rental());
        assertEquals("COMPLETED", row.get("status"));
        assertEquals(cost, ((Number) row.get("cost")).intValue());
        assertEquals(penalty, ((Number) row.get("penalty")).intValue());
        assertEquals(late, hasDebt(s.client().id()), "debt only after a late return");
        assertEquals("NEEDS_SANITATION", kitStatus(s.kit()));
        assertConsistent();
    }

    static Stream<Arguments> exactReturns() {
        long hour = 3_600_000_000L;
        return Stream.of(
                arguments("в момент выдачи", 0L, 150, 0, false),
                arguments("ровно 1 ч", hour, 150, 0, false),
                arguments("1 ч + 1 мкс", hour + 1, 300, 0, false),
                arguments("24 ч − 1 мкс", 24 * hour - 1, 1500, 0, false),
                arguments("ровно 24 ч", 24 * hour, 1500, 500, true));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("exactReturns")
    @DisplayName("принудительное закрытие с точным временем: границы часа и 24 ч")
    void forcedCloseExactBoundaries(String label, long micros, int cost, int penalty, boolean late)
            throws Exception {
        Setup s = issued();
        Account admin = newAdmin();
        db.update(
                "update rental set started_at=date_trunc('second',clock_timestamp())-interval '30 hours' where id=?",
                s.rental());
        Instant started =
                db.queryForObject("select started_at from rental where id=?", Timestamp.class, s.rental()).toInstant();
        Instant returned = started.plus(micros, ChronoUnit.MICROS);
        JsonNode r =
                expect(
                        200,
                        send(
                                "POST",
                                "/api/admin/rentals/" + s.rental() + "/close",
                                admin,
                                Map.of("pointCode", s.point(), "returnedAt", returned.toString(), "reason", label)));
        assertEquals(cost, r.get("cost").asInt(), label);
        assertEquals(penalty, r.get("penalty").asInt(), label);
        assertEquals(late, hasDebt(s.client().id()), label);
        assertEquals(
                returned,
                db.queryForObject("select ended_at from rental where id=?", Timestamp.class, s.rental()).toInstant());
        assertEquals("NEEDS_SANITATION", kitStatus(s.kit()));
        assertConsistent();
    }

    /** A rental returned through the partner at its own point; the client opened a dispute. */
    record Disputed(Setup setup, long dispute, Account admin) {}

    Disputed returnedAndDisputed(String startedAgo) throws Exception {
        Setup s = issued();
        startedAgo(s.rental(), startedAgo);
        expect(200, giveBack(s.partner(), s.kit()));
        long dispute =
                expect(
                                200,
                                send(
                                        "POST",
                                        "/api/rentals/" + s.rental() + "/disputes",
                                        s.client(),
                                        Map.of("description", "Списание неверно")))
                        .get("id")
                        .asLong();
        return new Disputed(s, dispute, newAdmin());
    }

    Resp resolve(Account admin, long dispute, Map<String, Object> decision) throws Exception {
        return send("POST", "/api/admin/disputes/" + dispute + "/resolve", admin, decision);
    }

    Map<String, Object> rentalRow(long id) {
        return db.queryForMap("select status,started_at,ended_at,cost,penalty,return_point_id from rental where id=?", id);
    }

    Map<String, Object> disputeRow(long id) {
        return db.queryForMap("select status,decision,resolved_by,resolved_at from dispute where id=?", id);
    }

    @Test
    @DisplayName("повторный отказ и запоздалое принятие спора не меняют решение")
    void repeatedDecisionDoesNotChangeState() throws Exception {
        Disputed d = returnedAndDisputed("2 hours 30 minutes");
        Account second = newAdmin();
        expect(200, resolve(d.admin(), d.dispute(), Map.of("accepted", false, "reason", "Данные верны")));
        var dispute = disputeRow(d.dispute());
        var rental = rentalRow(d.setup().rental());
        long before = lastAuditId();

        expect(409, resolve(second, d.dispute(), Map.of("accepted", false, "reason", "Повторный отказ")));
        Instant earlier = ((Timestamp) rental.get("started_at")).toInstant().plusSeconds(1800);
        expect(
                409,
                resolve(
                        second,
                        d.dispute(),
                        Map.of("accepted", true, "reason", "Пересчёт", "pointCode", d.setup().point(), "returnedAt", earlier.toString())));

        assertEquals(dispute, disputeRow(d.dispute()));
        assertEquals("REJECTED", dispute.get("status"));
        assertEquals("Данные верны", dispute.get("decision"));
        assertEquals(rental, rentalRow(d.setup().rental()));
        assertEquals(before, lastAuditId(), "nothing journaled for refused decisions");
        JsonNode mine = expect(200, send("GET", "/api/disputes", d.setup().client(), null));
        assertEquals("Данные верны", mine.get(0).get("decision").asString());
    }

    @RepeatedTest(3)
    @DisplayName("два администратора решают один спор одновременно: один победитель")
    void concurrentDecisionsHaveOneWinner() throws Exception {
        Disputed d = returnedAndDisputed("1 hour 30 minutes");
        Account second = newAdmin();
        long before = lastAuditId();
        List<Object> r;
        try (var lock = rowLock("dispute", d.dispute())) {
            r =
                    inOrder(
                            lock,
                            List.of(
                                    () -> resolve(d.admin(), d.dispute(), Map.of("accepted", true, "reason", "Принято")),
                                    () -> resolve(second, d.dispute(), Map.of("accepted", false, "reason", "Отклонено"))));
        }
        expect(200, (Resp) r.get(0));
        expect(409, (Resp) r.get(1));
        var row = disputeRow(d.dispute());
        assertEquals("ACCEPTED", row.get("status"));
        assertEquals(d.admin().id(), ((Number) row.get("resolved_by")).longValue());
        assertEquals(1, auditCount(before, "RESOLVE", "DISPUTE", d.dispute()));
    }

    @Test
    @DisplayName("корректировка закрытой аренды: новая сумма, набор не трогается, долг отдельно")
    void correctionOfClosedRental() throws Exception {
        Disputed d = returnedAndDisputed("25 hours");
        Setup s = d.setup();
        assertTrue(hasDebt(s.client().id()));
        // The kit has already gone back into circulation and is booked by another client.
        expect(200, sanitize(s.partner(), s.kit(), "CLEANED", null));
        JsonNode next = book(newClient(), s.point());
        assertEquals(s.kit(), next.get("kit_code").asString());

        Instant started = ((Timestamp) rentalRow(s.rental()).get("started_at")).toInstant();
        Instant corrected = started.plus(2, ChronoUnit.HOURS);
        JsonNode resolved =
                expect(
                        200,
                        resolve(
                                d.admin(),
                                d.dispute(),
                                Map.of("accepted", true, "reason", "Вернул через два часа", "pointCode", s.point(), "returnedAt", corrected.toString())));
        assertEquals("ACCEPTED", resolved.get("status").asString());
        var rental = rentalRow(s.rental());
        assertEquals("COMPLETED", rental.get("status"));
        assertEquals(corrected, ((Timestamp) rental.get("ended_at")).toInstant());
        assertEquals(300, ((Number) rental.get("cost")).intValue());
        assertEquals(0, ((Number) rental.get("penalty")).intValue());
        assertEquals("RESERVED", kitStatus(s.kit()), "the correction must not touch the kit");
        assertEquals("BOOKED", rentalStatus(next.get("id").asLong()));
        // README: the debt of a closed rental is settled separately through debt/clear.
        assertTrue(hasDebt(s.client().id()));
        expect(200, send("POST", "/api/admin/accounts/" + s.client().id() + "/debt/clear", d.admin(), Map.of("reason", "Пересчитано")));
        assertFalse(hasDebt(s.client().id()));
        assertConsistent();
    }

    @Test
    @DisplayName("недопустимые корректировки отклоняются, аренда и спор не меняются")
    void invalidCorrectionsAreRejected() throws Exception {
        Disputed d = returnedAndDisputed("3 hours");
        Setup s = d.setup();
        // Move the whole rental one hour into the past to have room between ended_at and now.
        db.update(
                "update rental set started_at=started_at-interval '1 hour',ended_at=ended_at-interval '1 hour' where id=?",
                s.rental());
        var rental = rentalRow(s.rental());
        Instant start = ((Timestamp) rental.get("started_at")).toInstant();
        Instant end = ((Timestamp) rental.get("ended_at")).toInstant();
        String otherPoint = newPoint();
        long before = lastAuditId();
        var cases = new LinkedHashMap<String, Map<String, Object>>();
        cases.put("later than the actual return", Map.of("pointCode", s.point(), "returnedAt", end.plusSeconds(1800).toString()));
        cases.put("another point", Map.of("pointCode", otherPoint, "returnedAt", end.minusSeconds(600).toString()));
        cases.put("before the start", Map.of("pointCode", s.point(), "returnedAt", start.minusSeconds(1).toString()));
        cases.put("in the future", Map.of("pointCode", s.point(), "returnedAt", Instant.now().plusSeconds(3600).toString()));
        cases.put("without a point", Map.of("returnedAt", end.minusSeconds(600).toString()));
        for (var entry : cases.entrySet()) {
            var decision = new HashMap<String, Object>(entry.getValue());
            decision.put("accepted", true);
            decision.put("reason", entry.getKey());
            expect(400, resolve(d.admin(), d.dispute(), decision));
            assertEquals(rental, rentalRow(s.rental()), entry.getKey());
            assertEquals("OPEN", disputeRow(d.dispute()).get("status"), entry.getKey());
        }
        assertEquals(before, lastAuditId());
    }

    @Test
    @DisplayName("SR-DS-13 · завершённую аренду нельзя закрыть повторно, бронь нельзя переписать спором")
    void closedOrBookedRentalsCannotBeClosedAgain() throws Exception {
        Disputed d = returnedAndDisputed("1 hour 10 minutes");
        var completed = rentalRow(d.setup().rental());
        expect(
                409,
                send("POST", "/api/admin/rentals/" + d.setup().rental() + "/close", d.admin(), Map.of("pointCode", d.setup().point(), "reason", "Повтор")));
        assertEquals(completed, rentalRow(d.setup().rental()));

        Setup booked = booked();
        long dispute =
                expect(200, send("POST", "/api/rentals/" + booked.rental() + "/disputes", booked.client(), Map.of("description", "Не выдали")))
                        .get("id")
                        .asLong();
        expect(
                409,
                resolve(
                        d.admin(),
                        dispute,
                        Map.of("accepted", true, "reason", "Пересчёт", "pointCode", booked.point(), "returnedAt", Instant.now().minusSeconds(60).toString())));
        assertEquals("OPEN", disputeRow(dispute).get("status"));
        assertEquals("BOOKED", rentalStatus(booked.rental()));
        assertEquals("RESERVED", kitStatus(booked.kit()));
        expect(409, send("POST", "/api/admin/rentals/" + booked.rental() + "/close", d.admin(), Map.of("pointCode", booked.point(), "reason", "Закрыть бронь")));
        assertEquals("BOOKED", rentalStatus(booked.rental()));
        assertConsistent();
    }

    @Test
    @DisplayName("SR-DS-13 · повреждение, ремонт и повторная обработка без обхода санитарии")
    void damageRepairAndRepeatedSanitation() throws Exception {
        Setup s = issued();
        String pointB = newPoint();
        Account partnerB = newPartner(pointB);
        Account admin = newAdmin();
        expect(200, giveBack(partnerB, s.kit()));
        long before = lastAuditId();

        assertEquals("REPAIR", expect(200, sanitize(partnerB, s.kit(), "DAMAGED", "Скол")).get("status").asString());
        expect(404, sanitize(partnerB, s.kit(), "DAMAGED", "Повторно"));
        expect(404, sanitize(partnerB, s.kit(), "CLEANED", null));
        assertEquals("REPAIR", kitStatus(s.kit()));
        expect(409, send("POST", "/api/bookings", newClient(), Map.of("pointCode", pointB)));

        String kitPath = "/api/admin/kits/" + s.kit();
        expect(400, send("PUT", kitPath, admin, Map.of("status", "READY", "reason", "Готов")));
        assertEquals("REPAIR", kitStatus(s.kit()), "the admin cannot skip sanitation");
        expect(200, send("PUT", kitPath, admin, Map.of("status", "NEEDS_SANITATION", "reason", "Отремонтирован")));
        expect(409, send("POST", "/api/bookings", newClient(), Map.of("pointCode", pointB)));
        assertEquals("READY", expect(200, sanitize(partnerB, s.kit(), "CLEANED", null)).get("status").asString());
        expect(404, sanitize(partnerB, s.kit(), "CLEANED", null));
        expect(404, sanitize(partnerB, s.kit(), "DAMAGED", "После обработки"));
        assertEquals("READY", kitStatus(s.kit()));
        assertEquals(s.kit(), book(newClient(), pointB).get("kit_code").asString());

        long kitId = db.queryForObject("select id from kit where code=?", Long.class, s.kit());
        assertEquals(1, auditCount(before, "DAMAGED", "KIT", kitId));
        assertEquals(1, auditCount(before, "CLEANED", "KIT", kitId));
        assertEquals(
                "Скол",
                db.queryForObject("select reason from audit_event where id>? and action='DAMAGED' and object_id=?", String.class, before, kitId));
        assertConsistent();
    }

    @Test
    @DisplayName("SR-DS-13 · набор в аренде нельзя обработать, отремонтировать, переместить или удалить")
    void rentedKitIsOutOfReach() throws Exception {
        Setup s = issued();
        Account admin = newAdmin();
        String other = newPoint();
        // 404 rather than 409 from SR-DS-13: see KnownDefectsTest.
        expect(404, sanitize(s.partner(), s.kit(), "CLEANED", null));
        expect(404, send("PUT", "/api/admin/kits/" + s.kit(), admin, Map.of("status", "REPAIR", "reason", "Ремонт")));
        expect(404, send("POST", "/api/admin/kits/" + s.kit() + "/move", admin, Map.of("pointCode", other, "reason", "Перемещение")));
        expect(409, send("DELETE", "/api/admin/kits/" + s.kit(), admin, Map.of("reason", "Списание")));
        assertEquals("IN_RENT", kitStatus(s.kit()));
        assertEquals("ACTIVE", rentalStatus(s.rental()));

        Setup reserved = booked();
        expect(404, giveBack(reserved.partner(), reserved.kit()));
        assertEquals("BOOKED", rentalStatus(reserved.rental()));
        assertEquals("RESERVED", kitStatus(reserved.kit()));
        assertConsistent();
    }
}
