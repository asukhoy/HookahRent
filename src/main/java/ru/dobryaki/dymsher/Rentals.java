package ru.dobryaki.dymsher;

import static ru.dobryaki.dymsher.Store.*;

import io.swagger.v3.oas.annotations.media.Schema;

import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.time.*;
import java.util.*;

@org.springframework.stereotype.Service
@Transactional
class Rentals {
    private final Store db;
    private static final String ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";
    private final SecureRandom rng = new SecureRandom();

    Rentals(Store db) {
        this.db = db;
    }

    record Booking(
            @Schema(example = "PT-0001") String pointCode,
            @Schema(example = "TF-BASE") String tariffCode) {}

    record Issue(@Schema(example = "ABCD23") String bookingCode) {}

    record ReturnKit(@Schema(example = "KIT-0013") String kitCode) {}

    record Cleaning(
            @Schema(allowableValues = {"CLEANED", "DAMAGED"}) String result, String comment) {}

    static final String HISTORY =
            """
select r.id,r.status,k.code as kit_code,p.code as issue_point,b.code as return_point,
r.booked_at,r.booking_expires_at,r.started_at,r.ended_at,
case when r.status='ACTIVE' then least(r.cost_cap,r.hourly_rate*greatest(1,ceil(extract(epoch from (statement_timestamp()-r.started_at))/3600))) else r.cost end cost,r.penalty,r.tariff_code,
case when r.status='BOOKED' and r.booking_expires_at>now() then r.booking_code end as booking_code
from rental r join kit k on k.id=r.kit_id join point p on p.id=r.issue_point_id
left join point b on b.id=r.return_point_id where r.client_id=?
""";

    public Object history() {
        return db.list(HISTORY + " order by r.id desc", db.user());
    }

    public Object rental(long id) {
        return db.one(HISTORY + " and r.id=?", db.user(), id);
    }

    private String code(long point) {
        String value;
        do {
            var b = new StringBuilder();
            for (int i = 0; i < 6; i++) b.append(ALPHABET.charAt(rng.nextInt(32)));
            value = b.toString();
        } while (!db.list(
                        "select 1 from rental where issue_point_id=? and booking_code=? and"
                                + " status='BOOKED'",
                        point,
                        value)
                .isEmpty());
        return value;
    }

    public Object book(Booking input) {
        var client = db.actor();
        if ((boolean) client.get("has_debt")) throw error(409, "Сначала погасите задолженность");
        long point =
                id(
                        db.one(
                                "select id from point where code=? and active",
                                required(input.pointCode(), 16)));
        var kits =
                db.list(
                        "select id from kit where point_id=? and status='READY' order by id limit 1"
                                + " for update",
                        point);
        if (kits.isEmpty()) throw error(409, "Нет готовых наборов");
        long kit = id(kits.getFirst());
        long rental =
                id(
                        db.one(
                                """
insert into rental(client_id,kit_id,issue_point_id,status,booking_code,booking_expires_at,
    tariff_code,hourly_rate,cost_cap,max_duration_hours,loss_fee,late_return_fee)
select ?,?,?,'BOOKED',?,clock_timestamp()+interval '15 minutes',code,hourly_rate,cost_cap,max_duration_hours,loss_fee,late_return_fee
from tariff where active and (cast(? as text) is null or code=?) order by id limit 1 returning id
""",
                                db.user(),
                                kit,
                                point,
                                code(point),
                                input.tariffCode(),
                                input.tariffCode()));
        db.update("update kit set status='RESERVED' where id=?", kit);
        return rental(rental);
    }

    public Object cancel(long id) {
        db.actor();
        var row =
                db.one(
                        "select kit_id,status from rental where id=? and client_id=?",
                        id,
                        db.user());
        if (!"BOOKED".equals(row.get("status"))) throw error(409, "Бронь уже закрыта");
        db.update("update rental set status='CANCELLED' where id=?", id);
        db.update("update kit set status='READY' where id=?", row.get("kit_id"));
        return rental(id);
    }

    public Object bookings() {
        return db.list(
                "select r.id,k.code as kit_code,r.status,r.booking_expires_at from rental r join"
                    + " kit k on k.id=r.kit_id where r.issue_point_id=? and r.status='BOOKED' and"
                    + " booking_expires_at>now()",
                db.point());
    }

    public Object kits() {
        return db.list("select code,status from kit where point_id=? order by code", db.point());
    }

    public Object issue(Issue input) {
        long point = db.point();
        String code = required(input.bookingCode(), 6);
        if (!db.list(
                        "select 1 from point_code_guard where point_id=? and"
                                + " locked_until>clock_timestamp()",
                        point)
                .isEmpty()) throw error(429, "Выдача временно приостановлена");
        var rows =
                db.list(
                        """
update rental r set status='ACTIVE',started_at=clock_timestamp()
where issue_point_id=? and booking_code=? and status='BOOKED' and booking_expires_at>clock_timestamp()
and exists(select 1 from app_user u where u.id=r.client_id and u.status='ACTIVE' and not u.has_debt)
returning id,kit_id
""",
                        point,
                        code);
        if (rows.isEmpty()) {
            db.update(
                    """
insert into point_code_guard(point_id,failures,window_start) values(?,1,now())
on conflict(point_id) do update set
failures=case when point_code_guard.window_start<=now()-interval '10 minutes' then 1 else point_code_guard.failures+1 end,
window_start=case when point_code_guard.window_start<=now()-interval '10 minutes' then now() else point_code_guard.window_start end
""",
                    point);
            db.update(
                    "update point_code_guard set locked_until=now()+interval '10 minutes' where"
                            + " point_id=? and failures>=5",
                    point);
            // Commit the failed attempt even though the HTTP response is a rejection.
            return ResponseEntity.status(404)
                    .body(
                            new ru.dobryaki.dymsher.shared.api.ApiError(
                                    "NOT_FOUND", "Действующая бронь не найдена"));
        }
        var r = rows.getFirst();
        var kit =
                db.one(
                        "update kit set status='IN_RENT',point_id=null where id=? and"
                                + " status='RESERVED' and point_id=? returning code,status",
                        r.get("kit_id"),
                        point);
        db.audit("ISSUE", "RENTAL", id(r), "Выдача");
        return Map.of("rentalId", id(r), "kit", kit);
    }

    private static final String LATE =
            "started_at + max_duration_hours * interval '1 hour' <= statement_timestamp()";
    private static final String PRICE =
            "least(cost_cap,hourly_rate*greatest(1,ceil(extract(epoch from"
                    + " (statement_timestamp()-started_at))/3600)))";

    public Object accept(ReturnKit input) {
        long point = db.point();
        KitCode.validate(input.kitCode());
        long kit = id(db.one("select id from kit where code=?", input.kitCode()));
        var r =
                db.one(
                        "update rental set"
                            + " status='COMPLETED',ended_at=statement_timestamp(),return_point_id=?,cost="
                                + PRICE
                                + ",penalty=case when "
                                + LATE
                                + " then late_return_fee else 0 end where kit_id=? and status in"
                                + " ('ACTIVE','OVERDUE') returning id,client_id,cost,penalty,"
                                + LATE
                                + " as late",
                        point,
                        kit);
        if ((boolean) r.get("late"))
            db.update("update app_user set has_debt=true where id=?", r.get("client_id"));
        db.update("update kit set status='NEEDS_SANITATION',point_id=? where id=?", point, kit);
        db.audit("RETURN", "RENTAL", id(r), "Возврат");
        r.remove("client_id");
        return r;
    }

    public Object sanitize(String code, Cleaning input) {
        boolean clean = "CLEANED".equals(input.result());
        check(clean || "DAMAGED".equals(input.result()));
        var kit =
                db.one(
                        "update kit set status=? where point_id=? and code=? and"
                                + " status='NEEDS_SANITATION' returning id,code,status",
                        clean ? "READY" : "REPAIR",
                        db.point(),
                        code);
        db.audit(
                input.result(),
                "KIT",
                id(kit),
                clean && input.comment() == null ? "Обработан" : input.comment());
        return kit;
    }

    public Object summary() {
        long point = db.point();
        return db.list(
                "select r.id,k.code kit_code,r.status,r.started_at,r.ended_at from rental r join"
                        + " kit k on k.id=r.kit_id where r.issue_point_id=? or r.return_point_id=?"
                        + " order by r.id desc",
                point,
                point);
    }

    @Scheduled(fixedDelay = 30000)
    public void maintain() {
        db.lock();
        db.update("delete from registration_event where at_time<now()-interval '1 hour'");
        db.update("delete from security_event where at_time<now()-interval '30 days'");
        db.update("delete from login_attempt where occurred_at<now()-interval '15 minutes'");
        db.update(
                """
with expired as (update rental set status='CANCELLED' where status='BOOKED' and booking_expires_at<=now() returning kit_id)
update kit set status='READY' where id in (select kit_id from expired)
""");
        for (var r :
                db.list(
                        "update rental set status='OVERDUE',cost="
                                + PRICE
                                + ",penalty=loss_fee where status='ACTIVE' and "
                                + LATE
                                + " returning client_id,kit_id")) {
            db.update("update kit set status='LOST' where id=?", r.get("kit_id"));
            db.update("update app_user set has_debt=true where id=?", r.get("client_id"));
        }
    }
}
