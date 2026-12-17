package ru.dobryaki.dymsher;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;

import tools.jackson.databind.JsonNode;

import java.util.*;
import java.util.concurrent.*;

/**
 * T-03 · SR-DS-09 · D-03. The existing codeLimit test sends five wrong codes one after another
 * from one partner. It cannot distinguish a counter shared by the point from a counter per
 * partner or per request, and it cannot see a check-then-act race between parallel attempts.
 */
@DisplayName("T-03 · SR-DS-09 · D-03 · лимит неверных кодов общий для точки")
class PointCodeLimitTest extends ApiTestBase {

    @RepeatedTest(3)
    @DisplayName("параллельные неверные коды трёх партнёров точки A не трогают точку B")
    void parallelWrongCodesLockOnlyTheirPoint() throws Exception {
        String pointA = newPoint(), pointB = newPoint();
        String kitA = newKit(pointA, "READY");
        newKit(pointB, "READY");
        newKit(pointB, "READY");
        var partnersA = List.of(newPartner(pointA), newPartner(pointA), newPartner(pointA));
        Account partnerB = newPartner(pointB);
        JsonNode bookingA = book(newClient(), pointA);
        JsonNode bookingB = book(newClient(), pointB);
        long rentalA = bookingA.get("id").asLong();

        // Eight wrong codes from three partners of A and one valid issue at B start at once.
        var gate = new CountDownLatch(1);
        List<Future<Resp>> wrong = new ArrayList<>();
        Future<Resp> atB;
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 8; i++) {
                Account partner = partnersA.get(i % 3);
                String bad = "00000" + i;
                wrong.add(
                        pool.submit(
                                () -> {
                                    gate.await();
                                    return issue(partner, bad);
                                }));
            }
            atB =
                    pool.submit(
                            () -> {
                                gate.await();
                                return issue(partnerB, code(bookingB));
                            });
            gate.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (var f : wrong) statuses.add(f.get(60, SECONDS).status());
            assertEquals(5, Collections.frequency(statuses, 404), "codes checked: " + statuses);
            assertEquals(3, Collections.frequency(statuses, 429), "codes refused: " + statuses);
            assertEquals(200, atB.get(60, SECONDS).status(), "point B must keep working");
        }
        assertEquals(5, failures(pointA));
        assertTrue(
                db.queryForObject(
                        "select locked_until>clock_timestamp() from point_code_guard where point_id=?",
                        Boolean.class,
                        pointId(pointA)));
        assertEquals(0, failures(pointB));

        // During the lock even the valid code is refused without being checked.
        expect(429, issue(partnersA.get(1), code(bookingA)));
        assertEquals("BOOKED", rentalStatus(rentalA));
        assertNull(db.queryForObject("select started_at from rental where id=?", Object.class, rentalA));
        assertEquals("RESERVED", kitStatus(kitA));
        assertEquals(pointA, kitPoint(kitA));
        assertEquals(5, failures(pointA), "a refused attempt must not move the counter");

        // Point B still issues a new booking while A is locked.
        JsonNode secondB = book(newClient(), pointB);
        expect(200, issue(partnerB, code(secondB)));

        // The window is over: shift the stored times instead of waiting ten minutes.
        db.update(
                "update point_code_guard set locked_until=clock_timestamp()-interval '1 second',"
                        + " window_start=window_start-interval '11 minutes' where point_id=?",
                pointId(pointA));
        expect(404, issue(partnersA.get(2), "000009"));
        assertEquals(1, failures(pointA), "a new window starts from one failure");
        expect(200, issue(partnersA.get(0), code(bookingA)));
        assertEquals("ACTIVE", rentalStatus(rentalA));
        assertEquals("IN_RENT", kitStatus(kitA));

        // Refusals are journaled without the code itself.
        eventually(
                () ->
                        db.queryForObject(
                                        "select count(*) from security_event where status=429 and endpoint='POST /api/partner/issue'"
                                                + " and actor = any(?)",
                                        Integer.class,
                                        (Object)
                                                partnersA.stream()
                                                        .map(a -> String.valueOf(a.id()))
                                                        .toArray(String[]::new))
                                >= 4,
                "429 refusals are journaled");
        assertEquals(
                0,
                db.queryForObject(
                        "select count(*) from security_event where endpoint like ? or endpoint like ?",
                        Integer.class,
                        "%" + code(bookingA) + "%",
                        "%" + code(bookingB) + "%"));
        assertConsistent();
    }
}
