package ru.dobryaki.dymsher;

import static ru.dobryaki.dymsher.Store.*;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import ru.dobryaki.dymsher.admin.catalog.*;

import java.time.*;
import java.util.*;

@org.springframework.stereotype.Service
@Transactional
class Catalog {
    private final Store db;
    private final Accounts accounts;

    Catalog(Store db, Accounts accounts) {
        this.db = db;
        this.accounts = accounts;
    }

    record Reason(String reason) {}

    record Partner(
            String email, String phone, String password, String partnerPointCode, String reason) {}

    record Assignment(String pointCode, String reason) {}

    record NewKit(
            @io.swagger.v3.oas.annotations.media.Schema(example = "KIT-0059") String code,
            @io.swagger.v3.oas.annotations.media.Schema(example = "PT-0001") String pointCode,
            String reason) {}

    record ChangeKit(String status, String reason) {}

    public Object points() {
        return db.list(
                "select p.code,p.name,p.address,count(k.id) as \"readyKits\" from point p left join"
                    + " kit k on k.point_id=p.id and k.status='READY' where p.active group by p.id"
                    + " order by p.code");
    }

    public Object tariffs() {
        return db.list("select * from tariff where active order by id");
    }

    public Object log() {
        return db.list(
                "select id,occurred_at,actor_id,action,object_type,object_id,reason,details::text"
                        + " as details from audit_event order by id desc limit 500");
    }

    public Object users() {
        return db.list(
                "select id,email,role,status,partner_point_id,has_debt from app_user order by id");
    }

    public Object user(long id) {
        return accounts.account(id);
    }

    public Object block(long id, String operation, Reason body) {
        db.actor();
        db.one(
                "update app_user set status=?,token_version=token_version+1 where id=? and"
                        + " role<>'ADMIN' returning id",
                operation.equals("block") ? "BLOCKED" : "ACTIVE",
                id);
        db.audit(operation, "ACCOUNT", id, body.reason());
        return user(id);
    }

    public Object clear(long id, Reason body) {
        db.actor();
        db.one(
                "update app_user set has_debt=false where id=? and has_debt and not exists(select 1"
                        + " from rental where client_id=? and status='OVERDUE') returning id",
                id,
                id);
        db.audit("CLEAR_DEBT", "ACCOUNT", id, body.reason());
        return user(id);
    }

    private long active(String code) {
        return id(db.one("select id from point where code=? and active", code));
    }

    public Object partner(Partner p) {
        db.actor();
        long uid =
                accounts.create(
                        p.email(),
                        p.phone(),
                        p.password(),
                        "PARTNER",
                        active(p.partnerPointCode()));
        db.audit("CREATE_PARTNER", "ACCOUNT", uid, p.reason());
        return user(uid);
    }

    public Object assign(long id, Assignment a) {
        db.actor();
        db.one(
                "update app_user set partner_point_id=? where id=? and role='PARTNER' returning id",
                active(a.pointCode()),
                id);
        db.audit("ASSIGN", "ACCOUNT", id, a.reason());
        return user(id);
    }

    public Object all(String group) {
        return db.list("select * from " + table(group) + " order by id");
    }

    public Object item(String group, String code) {
        return db.one("select * from " + table(group) + " where code=?", code);
    }

    private String table(String group) {
        return switch (group) {
            case "points" -> "point";
            case "kits" -> "kit";
            case "tariffs" -> "tariff";
            default -> throw error(404, "Нет каталога");
        };
    }

    private Object saved(String action, String type, String reason, Map<String, Object> row) {
        db.audit(action, type, id(row), reason);
        return row;
    }

    public Object create(CreatePointRequest p) {
        db.actor();
        check(required(p.code(), 16).matches("PT-[0-9]{4}"));
        return saved(
                "CREATE",
                "POINT",
                p.reason(),
                db.one(
                        "insert into point(code,name,address) values(?,?,?) returning *",
                        p.code(),
                        required(p.name(), 200),
                        required(p.address(), 300)));
    }

    public Object change(String code, UpdatePointRequest p) {
        db.actor();
        check(p.active() != null);
        if (!p.active()
                && !db.list(
                                "select 1 from rental r join point p on r.issue_point_id=p.id where"
                                        + " p.code=? and r.status='BOOKED'",
                                code)
                        .isEmpty()) throw error(409, "Есть брони");
        return saved(
                "UPDATE",
                "POINT",
                p.reason(),
                db.one(
                        "update point set name=?,address=?,active=? where code=? returning *",
                        required(p.name(), 200),
                        required(p.address(), 300),
                        p.active(),
                        code));
    }

    public Object create(NewKit k) {
        db.actor();
        KitCode.validate(k.code());
        return saved(
                "CREATE",
                "KIT",
                k.reason(),
                db.one(
                        "insert into kit(code,point_id) values(?,?) returning *",
                        k.code(),
                        active(k.pointCode())));
    }

    public Object change(String code, ChangeKit k) {
        db.actor();
        check("REPAIR".equals(k.status()) || "NEEDS_SANITATION".equals(k.status()));
        return saved(
                "UPDATE",
                "KIT",
                k.reason(),
                db.one(
                        "update kit set status=? where code=? and status in"
                                + " ('READY','NEEDS_SANITATION','REPAIR') returning *",
                        k.status(),
                        code));
    }

    public Object create(CreateTariffRequest t) {
        db.actor();
        check(required(t.code(), 32).matches("TF-[A-Z0-9-]+"));
        return saved(
                "CREATE",
                "TARIFF",
                t.reason(),
                db.one(
                        "insert into"
                            + " tariff(code,name,currency,hourly_rate,cost_cap,max_duration_hours,loss_fee,late_return_fee)"
                            + " values(?,?,?,?,?,?,?,?) returning *",
                        t.code(),
                        required(t.name(), 120),
                        t.currency(),
                        t.hourlyRate(),
                        t.costCap(),
                        t.maxDurationHours(),
                        t.lossFee(),
                        t.lateReturnFee()));
    }

    public Object change(String code, UpdateTariffRequest t) {
        db.actor();
        return saved(
                "UPDATE",
                "TARIFF",
                t.reason(),
                db.one(
                        "update tariff set"
                            + " name=?,currency=?,hourly_rate=?,cost_cap=?,max_duration_hours=?,loss_fee=?,late_return_fee=?,active=?"
                            + " where code=? returning *",
                        required(t.name(), 120),
                        t.currency(),
                        t.hourlyRate(),
                        t.costCap(),
                        t.maxDurationHours(),
                        t.lossFee(),
                        t.lateReturnFee(),
                        t.active(),
                        code));
    }

    public Object remove(String group, String code, Reason body) {
        db.actor();
        String table = table(group);
        if (group.equals("tariffs")
                && !db.list("select 1 from rental where tariff_code=?", code).isEmpty())
            throw error(409, "Тариф использован, отключите его");
        if (group.equals("kits")
                && !db.list(
                                "select 1 from kit where code=? and status in"
                                        + " ('RESERVED','IN_RENT','LOST')",
                                code)
                        .isEmpty()) throw error(409, "Набор занят");
        return saved(
                "DELETE",
                table,
                body.reason(),
                db.one("delete from " + table + " where code=? returning id,code", code));
    }
}
