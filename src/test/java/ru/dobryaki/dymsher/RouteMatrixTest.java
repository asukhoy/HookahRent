package ru.dobryaki.dymsher;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import tools.jackson.databind.JsonNode;

import java.util.*;

/** SR-DS-03, 04, 08, 10, 14, 17: boundary checks that ServerTest samples only partly. */
@ExtendWith(OutputCaptureExtension.class)
@DisplayName("SR-DS-03/04/08/10/14/17 · граница API")
class RouteMatrixTest extends ApiTestBase {

    enum Role {
        GUEST,
        CLIENT,
        PARTNER,
        ADMIN
    }

    static Set<Role> allowed(String path) {
        if (Set.of("/api/points", "/api/tariffs", "/api/auth/login", "/api/auth/register").contains(path))
            return EnumSet.allOf(Role.class);
        if (path.equals("/api/auth/me")) return EnumSet.of(Role.CLIENT, Role.PARTNER, Role.ADMIN);
        if (path.startsWith("/api/admin/")) return EnumSet.of(Role.ADMIN);
        if (path.startsWith("/api/partner/")) return EnumSet.of(Role.PARTNER, Role.ADMIN);
        if (path.startsWith("/api/bookings") || path.startsWith("/api/rentals") || path.startsWith("/api/disputes"))
            return EnumSet.of(Role.CLIENT);
        return EnumSet.noneOf(Role.class);
    }

    @Test
    @DisplayName("SR-DS-04 · клиентские, партнёрские и общие маршруты OpenAPI отклоняют чужие роли")
    void everyDocumentedRouteRejectsForeignRoles() throws Exception {
        JsonNode spec = expect(200, send("GET", "/v3/api-docs", null, null));
        // testing-preconditions: real objects that the entitled role could act on.
        Setup s = booked();
        var tokens = new EnumMap<Role, Account>(Role.class);
        tokens.put(Role.CLIENT, s.client());
        tokens.put(Role.PARTNER, s.partner());
        tokens.put(Role.ADMIN, newAdmin());
        var bodies =
                Map.<String, Object>of(
                        "POST /api/bookings", Map.of("pointCode", s.point()),
                        "POST /api/rentals/{id}/disputes", Map.of("description", "Проверка ролей"),
                        "POST /api/partner/issue", Map.of("bookingCode", code(s.booking())),
                        "POST /api/partner/return", Map.of("kitCode", s.kit()),
                        "POST /api/partner/kits/{code}/sanitation", Map.of("result", "CLEANED"));
        assertEquals("BOOKED", expect(200, send("GET", "/api/rentals/" + s.rental(), s.client(), null)).get("status").asString());
        assertTrue(expect(200, send("GET", "/api/partner/bookings", s.partner(), null)).toString().contains(s.kit()));
        long audit = lastAuditId();
        int operations = 0, checked = 0;
        for (var path : spec.get("paths").properties()) {
            // The 22 admin operations are covered by ServerTest.allAdminOperationsRequireAdmin.
            if (path.getKey().startsWith("/api/admin/")) continue;
            String concrete =
                    path.getKey().replace("{id}", String.valueOf(s.rental())).replace("{code}", s.kit());
            Set<Role> allowed = allowed(path.getKey());
            assertFalse(allowed.isEmpty(), "route without an access rule in the test: " + path.getKey());
            for (var operation : path.getValue().properties()) {
                String method = operation.getKey().toUpperCase(Locale.ROOT);
                Object body = bodies.get(method + " " + path.getKey());
                operations++;
                for (Role role : Role.values()) {
                    if (allowed.contains(role)) continue;
                    Resp r = send(method, concrete, tokens.get(role), body);
                    assertEquals(role == Role.GUEST ? 401 : 403, r.status(), method + " " + concrete + " as " + role);
                    checked++;
                }
            }
        }
        assertEquals(17, operations, "documented non-admin operations");
        assertEquals(31, checked, "role checks");
        // access-side-effects: nothing changed after the refusals.
        assertEquals(audit, lastAuditId(), "a rejected request changed data");
        assertEquals("BOOKED", rentalStatus(s.rental()));
        assertEquals("RESERVED", kitStatus(s.kit()));
        assertEquals(0, failures(s.point()), "a refused issue reached the code check");
        assertEquals(0, db.queryForObject("select count(*) from dispute where rental_id=?", Integer.class, s.rental()));
        // testing-positive: the entitled role performs the same request on the same objects.
        expect(200, issue(s.partner(), code(s.booking())));
        assertEquals("ACTIVE", rentalStatus(s.rental()));

        // Routes outside the specification stay closed; the catalog group cannot name a table.
        expect(403, send("GET", "/api/internal/anything", tokens.get(Role.ADMIN), null));
        expect(401, send("GET", "/api/internal/anything", null, null));
        Resp table = send("GET", "/api/admin/app_user", tokens.get(Role.ADMIN), null);
        expect(404, table);
        assertFalse(table.raw().contains("password_hash"));
    }

    @Test
    @DisplayName("SR-DS-03 · ответы партнёру без контактов клиента и кода брони")
    void partnerSeesNoClientContactsOrCodes() throws Exception {
        Setup s = booked();
        Account another = newClient();
        newKit(s.point(), "READY");
        JsonNode pending = book(another, s.point());
        var raw = new ArrayList<String>();
        raw.add(expect200(issue(s.partner(), code(s.booking()))));
        raw.add(expect200(send("GET", "/api/partner/bookings", s.partner(), null)));
        raw.add(expect200(send("GET", "/api/partner/kits", s.partner(), null)));
        raw.add(expect200(giveBack(s.partner(), s.kit())));
        raw.add(expect200(send("GET", "/api/partner/rentals", s.partner(), null)));
        raw.add(expect200(sanitize(s.partner(), s.kit(), "CLEANED", null)));
        assertTrue(raw.get(1).contains(pending.get("kit_code").asString()), "bookings list is not empty");
        assertTrue(raw.get(4).contains(s.kit()), "rentals list is not empty");
        for (String body : raw)
            for (String secret :
                    List.of(
                            s.client().email(), s.client().phone(), another.email(), another.phone(),
                            code(s.booking()), code(pending), "booking_code", "client_id", "email", "phone"))
                assertFalse(body.contains(secret), "partner response contains " + secret);

        JsonNode spec = expect(200, send("GET", "/v3/api-docs", null, null));
        for (var path : spec.get("paths").properties())
            if (path.getKey().startsWith("/api/partner/"))
                for (String field : List.of("phone", "email", "booking_code"))
                    assertFalse(path.getValue().toString().contains("\"" + field), path.getKey() + " documents " + field);

        // Those who are entitled still see them.
        assertTrue(pending.hasNonNull("booking_code"));
        JsonNode card = expect(200, send("GET", "/api/admin/accounts/" + another.id(), newAdmin(), null));
        assertEquals(another.email(), card.get("email").asString());
        assertEquals(another.phone(), card.get("phone").asString());
    }

    String expect200(Resp r) {
        expect(200, r);
        return r.raw();
    }

    @Test
    @DisplayName("SR-DS-17 · лишние поля возврата, брони и @class отклоняются без изменений")
    void undeclaredFieldsAreRejected() throws Exception {
        Setup s = issued();
        expect(400, send("POST", "/api/partner/return", s.partner(), Map.of("kitCode", s.kit(), "cost", 0)));
        expect(400, send("POST", "/api/partner/return", s.partner(), Map.of("kitCode", s.kit(), "returnedAt", "2020-01-01T00:00:00Z")));
        expect(400, send("POST", "/api/partner/return", s.partner(), Map.of("kitCode", s.kit(), "@class", "java.lang.ProcessBuilder")));
        assertEquals("ACTIVE", rentalStatus(s.rental()));
        assertEquals("IN_RENT", kitStatus(s.kit()));

        String point = newPoint();
        newKit(point, "READY");
        Account client = newClient();
        expect(400, send("POST", "/api/bookings", client, Map.of("pointCode", point, "status", "ACTIVE")));
        expect(400, send("POST", "/api/bookings", client, "[\"java.util.HashMap\",{\"pointCode\":\"" + point + "\"}]"));
        assertEquals(0, db.queryForObject("select count(*) from rental where client_id=?", Integer.class, client.id()));
        expect(400, send("POST", "/api/auth/register", null, Map.of(
                "@class", "ru.dobryaki.dymsher.Accounts$Registration", "email", "class@example.org",
                "phone", "+79990000001", "password", PASSWORD, "adultConfirmed", true)));
        assertEquals(0, db.queryForObject("select count(*) from app_user where email='class@example.org'", Integer.class));

        startedAgo(s.rental(), "90 minutes");
        JsonNode ok = expect(200, giveBack(s.partner(), s.kit()));
        assertEquals(300, ok.get("cost").asInt(), "the server computes the price itself");
    }

    @Test
    @DisplayName("SR-DS-10 · SQL в тексте спора сохраняется дословно, параметр пути типизирован")
    void sqlTextIsData() throws Exception {
        Setup s = issued();
        String text = "'); DELETE FROM rental; --";
        int rentalsBefore = db.queryForObject("select count(*) from rental", Integer.class);
        expect(200, send("POST", "/api/rentals/" + s.rental() + "/disputes", s.client(), Map.of("description", text)));
        assertEquals(text, expect(200, send("GET", "/api/disputes", s.client(), null)).get(0).get("description").asString());
        assertEquals(rentalsBefore, db.queryForObject("select count(*) from rental", Integer.class));
        expect(400, send("GET", "/api/rentals/1%20OR%201=1", s.client(), null));
        // Query parameters of the history are rejected since 51fd698: ServerTest.historyRejectsUnknownParameters.
    }

    @Test
    @DisplayName("SR-DS-14 · блок входа действует на пару учётная запись+IP и снимается по окончании окна")
    void loginLimitIsPerAccountAndExpires() throws Exception {
        Account target = insertUser("CLIENT", null);
        Account neighbour = insertUser("CLIENT", null);
        for (int i = 0; i < 5; i++) expect(401, login(target.email(), "Wrong-password-" + i));
        expect(429, login(target.email(), PASSWORD));
        expect(200, login(neighbour.email(), PASSWORD));
        db.update(
                "update login_attempt set occurred_at=occurred_at-interval '16 minutes' where email=?",
                target.email());
        expect(200, login(target.email(), PASSWORD));
    }

    @Test
    @DisplayName("SR-DS-08 · одинаковые пароли дают разные bcrypt-хеши, пароля нет в журнале")
    void passwordsAreSaltedAndNotLogged(CapturedOutput output) throws Exception {
        String password = "Same-" + UUID.randomUUID();
        var hashes = new ArrayList<String>();
        for (int i = 0; i < 2; i++) {
            String email = "salt" + i + "-" + UUID.randomUUID().toString().substring(0, 8) + "@example.org";
            long id =
                    expect(200, send("POST", "/api/auth/register", null, Map.of(
                                    "email", email, "phone", "+7988" + String.format("%07d", (int) (Math.random() * 1e7)),
                                    "password", password, "adultConfirmed", true)))
                            .get("id")
                            .asLong();
            hashes.add(db.queryForObject("select password_hash from app_user where id=?", String.class, id));
            expect(200, login(email, password));
        }
        assertNotEquals(hashes.get(0), hashes.get(1));
        for (String hash : hashes) {
            assertTrue(hash.startsWith("$2a$11$"), hash.substring(0, 7));
            assertTrue(passwords.matches(password, hash));
        }
        assertEquals(0, db.queryForObject(
                "select count(*) from app_user u where u::text like ?", Integer.class, "%" + password + "%"));
        assertFalse(output.getAll().contains(password));
    }
}
