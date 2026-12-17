package ru.dobryaki.dymsher;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import tools.jackson.databind.JsonNode;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;

/**
 * Checks written against the text of SR/D that the current server does not satisfy. They are
 * excluded from the default build (tag known-defect) so the regression suite stays meaningful,
 * and run explicitly with: mvn test -Dgroups=known-defect -Dtest.excludedGroups=
 *
 * <p>Each test is expected to FAIL until the server author decides on a fix or the requirement
 * text is changed. Server logic is not changed here.
 */
@Tag("known-defect")
@ExtendWith(OutputCaptureExtension.class)
@DisplayName("Расхождения с SR/D, ожидающие решения автора сервера")
class KnownDefectsTest extends ApiTestBase {

    @Test
    @DisplayName("SR-DS-13 · возврат по брони должен давать 409, а не 404")
    void returnOfBookedRentalIs409() throws Exception {
        Setup s = booked();
        expect(409, giveBack(s.partner(), s.kit()));
    }

    @Test
    @DisplayName("SR-DS-13 · обработка набора в аренде должна давать 409, а не 404")
    void sanitationOfRentedKitIs409() throws Exception {
        Setup s = issued();
        expect(409, sanitize(s.partner(), s.kit(), "CLEANED", null));
    }

    @Test
    @DisplayName("SR-DS-21 · в журнале полный стек-трейс под requestId ответа")
    void unexpectedErrorIsLoggedWithStackTrace(CapturedOutput output) throws Exception {
        Setup s = issued();
        long kitId = db.queryForObject("select id from kit where code=?", Long.class, s.kit());
        String fn = "t_fail_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        db.execute("create function " + fn + "() returns trigger language plpgsql as 'begin raise exception ''artificial failure''; end'");
        db.execute("create trigger " + fn + " before update on kit for each row when (old.id=" + kitId + ") execute function " + fn + "()");
        Resp failed;
        try {
            failed = giveBack(s.partner(), s.kit());
        } finally {
            db.execute("drop trigger " + fn + " on kit");
            db.execute("drop function " + fn + "()");
        }
        expect(500, failed);
        String log = output.getAll();
        int at = log.indexOf("request=" + failed.requestId());
        assertTrue(at >= 0, "request id is logged");
        String tail = log.substring(at);
        assertTrue(tail.contains("artificial failure"), "root cause is logged");
        assertTrue(tail.contains("\tat ru.dobryaki.dymsher."), "stack trace is logged");
    }

    @Test
    @DisplayName("D-01/SR-DS-16 · запрос заблокированного партнёра в очереди должен получать 401")
    void blockedPartnerInFlightGets401() throws Exception {
        Setup s = booked();
        Resp stale;
        try (var lock = serverLock();
                var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var waiting = pool.submit(() -> issue(s.partner(), code(s.booking())));
            lock.awaitBlocked(1);
            try (var conn = TestDatabase.connect(schema);
                    var st = conn.prepareStatement("update app_user set status='BLOCKED',token_version=token_version+1 where id=?")) {
                st.setLong(1, s.partner().id());
                st.executeUpdate();
            }
            lock.release();
            stale = waiting.get(30, SECONDS);
        }
        expect(401, stale);
    }

    @Test
    @DisplayName("README/D-02 · корректировка оплаченной поздней аренды не должна возвращать долг")
    void correctionOfPaidLateRentalKeepsDebtCleared() throws Exception {
        Setup s = issued();
        Account admin = newAdmin();
        startedAgo(s.rental(), "26 hours");
        expect(200, giveBack(s.partner(), s.kit()));
        assertTrue(hasDebt(s.client().id()));
        expect(200, send("POST", "/api/admin/accounts/" + s.client().id() + "/debt/clear", admin, Map.of("reason", "Оплачено")));
        assertFalse(hasDebt(s.client().id()));

        long dispute =
                expect(200, send("POST", "/api/rentals/" + s.rental() + "/disputes", s.client(), Map.of("description", "Вернул на час раньше")))
                        .get("id")
                        .asLong();
        Instant started = db.queryForObject("select started_at from rental where id=?", Timestamp.class, s.rental()).toInstant();
        JsonNode resolved =
                expect(
                        200,
                        send(
                                "POST",
                                "/api/admin/disputes/" + dispute + "/resolve",
                                admin,
                                Map.of(
                                        "accepted", true,
                                        "reason", "Сдан на час раньше, но после срока",
                                        "pointCode", s.point(),
                                        "returnedAt", started.plus(25, ChronoUnit.HOURS).toString())));
        assertEquals("ACCEPTED", resolved.get("status").asString());
        assertEquals(500, db.queryForObject("select penalty from rental where id=?", Integer.class, s.rental()));
        assertFalse(hasDebt(s.client().id()), "the already settled late fee became a debt again");
    }
}
