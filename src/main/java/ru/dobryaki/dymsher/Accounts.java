package ru.dobryaki.dymsher;

import static ru.dobryaki.dymsher.Store.*;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import ru.dobryaki.dymsher.shared.api.ApiException;

import java.time.*;
import java.util.*;

@org.springframework.stereotype.Service
class Accounts {
    private final Store db;
    private final BCryptPasswordEncoder passwords;
    private final JwtEncoder jwt;
    private final String dummy;

    Accounts(Store db, BCryptPasswordEncoder passwords, JwtEncoder jwt) {
        this.db = db;
        this.passwords = passwords;
        this.jwt = jwt;
        dummy = passwords.encode(UUID.randomUUID().toString());
    }

    record Registration(
            @Schema(example = "new@example.org") String email,
            @Schema(example = "+70000000111") String phone,
            @Schema(minLength = 12, format = "password") String password,
            @Schema(example = "true") Boolean adultConfirmed) {}

    record Login(
            @Schema(example = "client@demo.dymsher") String email,
            @Schema(format = "password") String password) {}

    static String email(String value) {
        String address = required(value, 254).toLowerCase(Locale.ROOT);
        check(address.matches("[^@\\s]+@[^@\\s]+[.][^@\\s]+"));
        return address;
    }

    long create(String email, String phone, String password, String role, Long point) {
        check(
                phone != null
                        && phone.matches("[+]?[0-9]{7,15}")
                        && password != null
                        && !password.isBlank()
                        && password.length() >= 12
                        && password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72);
        return id(
                db.one(
                        "insert into"
                            + " app_user(email,phone,password_hash,role,partner_point_id,adult_confirmed)"
                            + " values(?,?,?,?,?,true) returning id",
                        email(email),
                        phone,
                        passwords.encode(password),
                        role,
                        point));
    }

    @Bean
    @Profile("dev & !prod")
    ApplicationRunner seedDemoUsers(@Value("${DEMO_PASSWORD}") String password) {
        return args -> {
            int n = 0;
            for (String name : List.of("admin", "partner", "partner-b", "client")) {
                String address = name + "@demo.dymsher";
                n++;
                if (!db.list("select id from app_user where email=?", address).isEmpty()) continue;
                Long point =
                        name.startsWith("partner")
                                ? id(
                                        db.one(
                                                "select id from point where code=?",
                                                n == 2 ? "PT-0001" : "PT-0002"))
                                : null;
                create(
                        address,
                        "+7000000000" + n,
                        password,
                        point != null ? "PARTNER" : name.toUpperCase(Locale.ROOT),
                        point);
            }
        };
    }

    @Transactional
    public Object register(Registration r, HttpServletRequest request) {
        check(Boolean.TRUE.equals(r.adultConfirmed()));
        db.list("select pg_advisory_xact_lock(hashtextextended(?,1))", request.getRemoteAddr());
        if (!db.list(
                        "select 1 from registration_event where ip=? and at_time>now()-interval '1"
                                + " hour' offset 9",
                        request.getRemoteAddr())
                .isEmpty()) throw error(429, "Лимит регистраций");
        db.update("insert into registration_event(ip) values(?)", request.getRemoteAddr());
        return account(create(r.email(), r.phone(), r.password(), "CLIENT", null));
    }

    Object account(long uid) {
        return db.one(
                "select u.id,email,phone,role,status,has_debt,adult_confirmed,p.code as point_code"
                    + " from app_user u left join point p on p.id=u.partner_point_id where u.id=?",
                uid);
    }

    public Object me() {
        return account(db.user());
    }

    @Transactional(noRollbackFor = ApiException.class)
    public Object login(Login input, HttpServletRequest request) {
        String address = email(input.email()), ip = request.getRemoteAddr();
        check(
                input.password() != null
                        && input.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length
                                <= 72);
        db.list("select pg_advisory_xact_lock(hashtextextended(?,0))", address + ip);
        // Login is identified by the submitted account, never by an optional bearer token.
        var rows = db.list("select id,password_hash,token_version,status from app_user where email=?",
                address);
        if (rows.isEmpty()) org.slf4j.MDC.remove("actor");
        else org.slf4j.MDC.put("actor", String.valueOf(id(rows.getFirst())));
        boolean active = !rows.isEmpty() && "ACTIVE".equals(rows.getFirst().get("status"));
        if (!db.list(
                        "select 1 from login_attempt where email=? and ip=? and"
                                + " occurred_at>now()-interval '15 minutes' offset 4",
                        address,
                        ip)
                .isEmpty()) throw error(429, "Повторите вход позже");
        if (!passwords.matches(
                        input.password(),
                        !active ? dummy : (String) rows.getFirst().get("password_hash"))
                || !active) {
            db.update("insert into login_attempt(email,ip) values(?,?)", address, ip);
            throw error(401, "Вход отклонён");
        }
        var row = rows.getFirst();
        Instant now = Instant.now();
        var claims =
                JwtClaimsSet.builder()
                        .issuer("dymsher")
                        .audience(List.of("api"))
                        .issuedAt(now)
                        .expiresAt(now.plusSeconds(3600))
                        .subject(String.valueOf(id(row)))
                        .claim("ver", row.get("token_version"))
                        .build();
        var token =
                jwt.encode(
                        JwtEncoderParameters.from(
                                JwsHeader.with(MacAlgorithm.HS256).build(), claims));
        return Map.of(
                "accessToken",
                token.getTokenValue(),
                "tokenType",
                "Bearer",
                "account",
                account(id(row)));
    }
}
