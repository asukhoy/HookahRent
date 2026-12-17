package ru.dobryaki.dymsher;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;

import ru.dobryaki.dymsher.shared.api.ApiException;

import java.util.*;

@org.springframework.stereotype.Repository
class Store {
    private final JdbcTemplate db;

    Store(JdbcTemplate db) {
        this.db = db;
    }

    static ApiException error(int status, String message) {
        return new ApiException(
                HttpStatus.valueOf(status), HttpStatus.valueOf(status).name(), message);
    }

    static void check(boolean ok) {
        if (!ok) throw error(400, "Проверьте поля запроса");
    }

    static String required(String value, int max) {
        check(value != null && !value.isBlank() && value.length() <= max);
        return value.strip();
    }

    static long id(Map<String, Object> row) {
        return (long) row.get("id");
    }

    List<Map<String, Object>> list(String sql, Object... args) {
        return db.queryForList(sql, args);
    }

    Map<String, Object> one(String sql, Object... args) {
        var rows = list(sql, args);
        if (rows.isEmpty()) throw error(404, "Объект не найден");
        return rows.getFirst();
    }

    int update(String sql, Object... args) {
        return db.update(sql, args);
    }

    // Serialize short state transitions across instances in this small deployment.
    void lock() {
        list("select pg_advisory_xact_lock(740721)");
    }

    long user() {
        return Long.parseLong(SecurityContextHolder.getContext().getAuthentication().getName());
    }

    Map<String, Object> actor() {
        lock();
        var auth = SecurityContextHolder.getContext().getAuthentication();
        list("select set_config('dymsher.actor',?,true)", auth.getName());
        return one(
                "select id,role,partner_point_id,has_debt from app_user where id=? and"
                        + " status='ACTIVE' and token_version=?",
                user(),
                auth.getDetails());
    }

    long point() {
        var current = actor();
        var point = current.get("partner_point_id");
        var request =
                ((org.springframework.web.context.request.ServletRequestAttributes)
                                org.springframework.web.context.request.RequestContextHolder
                                        .currentRequestAttributes())
                        .getRequest();
        String selected = request.getHeader("X-Point-Code");
        if ("ADMIN".equals(current.get("role"))) {
            return id(one("select id from point where code=? and active", required(selected, 16)));
        }
        if (selected != null) throw error(403, "Точку партнёра назначает администратор");
        if (point == null) throw error(403, "Нет назначенной точки");
        return id(one("select id from point where id=? and active", point));
    }

    void audit(String action, String type, long object, String reason) {
        update(
                "insert into audit_event(actor_id,action,object_type,object_id,reason)"
                        + " values(?,?,?,?,?)",
                user(),
                action,
                type,
                object,
                required(reason, 500));
    }
}
