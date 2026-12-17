package ru.dobryaki.dymsher;

import static ru.dobryaki.dymsher.Store.*;

import io.swagger.v3.oas.annotations.media.Schema;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.sql.Timestamp;
import java.time.*;
import java.util.*;

@org.springframework.stereotype.Service
@Transactional
class Cases {
    private final Store db;

    Cases(Store db) {
        this.db = db;
    }

    record Complaint(@Schema(example = "Возврат не отмечен партнёром") String description) {}

    record Decision(
            Boolean accepted,
            @Schema(example = "Проверено по журналу") String reason,
            @Schema(nullable = true, description = "Указать вместе с returnedAt для корректировки")
                    String pointCode,
            @Schema(nullable = true) Instant returnedAt) {}

    record Closure(String pointCode, Instant returnedAt, String reason) {}

    record Move(String pointCode, String reason) {}

    public Object open(long id, Complaint request) {
        db.actor();
        db.one("select id from rental where id=? and client_id=?", id, db.user());
        return db.one(
                "insert into dispute(rental_id,description) values(?,?) returning"
                        + " id,rental_id,status,created_at",
                id,
                required(request.description(), 1000));
    }

    public Object mine() {
        return db.list(
                "select"
                    + " d.id,d.rental_id,d.status,d.description,d.created_at,d.decision,d.resolved_at"
                    + " from dispute d join rental r on r.id=d.rental_id where r.client_id=? order"
                    + " by d.id desc",
                db.user());
    }

    public Object disputes() {
        return db.list("select * from dispute order by id desc");
    }

    public Object rentals() {
        return db.list(
                "select"
                    + " id,client_id,kit_id,issue_point_id,return_point_id,status,started_at,ended_at,cost,penalty"
                    + " from rental order by id desc");
    }

    public Object security() {
        return db.list("select * from security_event order by at_time desc limit 500");
    }

    public Object resolve(long id, Decision request) {
        db.actor();
        var dispute = db.one("select * from dispute where id=?", id);
        if (!"OPEN".equals(dispute.get("status"))) throw error(409, "Спор уже рассмотрен");
        check(request.accepted() != null);
        if (request.accepted() && request.returnedAt() != null)
            finish(
                    (long) dispute.get("rental_id"),
                    new Closure(request.pointCode(), request.returnedAt(), request.reason()),
                    true);
        else check(request.returnedAt() == null && request.pointCode() == null);
        db.audit("RESOLVE", "DISPUTE", id, request.reason());
        return db.one(
                "update dispute set status=?,decision=?,resolved_by=?,resolved_at=now() where id=?"
                        + " returning *",
                request.accepted() ? "ACCEPTED" : "REJECTED",
                required(request.reason(), 500),
                db.user(),
                id);
    }

    public Object close(long id, Closure request) {
        db.actor();
        return finish(id, request, false);
    }

    // Only a dispute may correct the price of an already returned rental.
    private Object finish(long id, Closure request, boolean correction) {
        var rental = db.one("select * from rental where id=? for update", id);
        boolean closed = "COMPLETED".equals(rental.get("status"));
        if (!Set.of("OVERDUE", "ACTIVE").contains(rental.get("status")) && !(closed && correction))
            throw error(409, "Недопустимый статус аренды");
        long point =
                id(
                        db.one(
                                "select id from point where code=? and active",
                                required(request.pointCode(), 16)));
        if (closed) check(Objects.equals(point, rental.get("return_point_id")));
        var start = ((Timestamp) rental.get("started_at")).toInstant();
        Instant end = request.returnedAt() == null ? Instant.now() : request.returnedAt();
        check(!end.isBefore(start) && !end.isAfter(Instant.now()));
        if (closed) check(!end.isAfter(((Timestamp) rental.get("ended_at")).toInstant()));
        boolean late =
                !end.isBefore(start.plusSeconds(3600L * (int) rental.get("max_duration_hours")));
        long hours =
                Math.max(
                        1,
                        (long) Math.ceil(Duration.between(start, end).toNanos() / 3600000000000.0));
        var result =
                db.one(
                        "update rental set"
                            + " status='COMPLETED',ended_at=?,return_point_id=?,cost=least(cost_cap,hourly_rate*?),penalty=case"
                            + " when ? then late_return_fee else 0 end where id=? returning"
                            + " id,status,ended_at,cost,penalty",
                        Timestamp.from(end),
                        point,
                        hours,
                        late,
                        id);
        if (!closed)
            db.one(
                    "update kit set point_id=?,status='NEEDS_SANITATION' where id=? and status in"
                            + " ('LOST','IN_RENT') returning id",
                    point,
                    rental.get("kit_id"));
        if (!closed || late)
            db.update("update app_user set has_debt=? where id=?", late, rental.get("client_id"));
        db.audit(closed ? "CORRECT_RETURN" : "FORCE_CLOSE", "RENTAL", id, request.reason());
        return result;
    }

    public Object move(String code, Move request) {
        db.actor();
        long point =
                id(
                        db.one(
                                "select id from point where code=? and active",
                                required(request.pointCode(), 16)));
        var kit =
                db.one(
                        "update kit set point_id=? where code=? and status in"
                            + " ('READY','NEEDS_SANITATION','REPAIR') and point_id<>? returning *",
                        point,
                        code,
                        point);
        db.audit("MOVE", "KIT", id(kit), request.reason());
        return kit;
    }
}
