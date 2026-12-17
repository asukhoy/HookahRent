package ru.dobryaki.dymsher;

import static org.junit.jupiter.api.Assertions.*;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import tools.jackson.databind.node.ObjectNode;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * SR-DS-05, SR-DS-15 in a separate application context with the prod profile. SERVER-REPORT
 * describes a manual prod run; this class makes it repeatable. Demo data is not loaded in prod,
 * so every account is created by the fixtures.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.profiles.active=prod", "server.address=127.0.0.1"})
@DisplayName("SR-DS-05/15 · профиль prod")
class ProdProfileTest extends ApiTestBase {

    static final List<String> CLOSED =
            List.of(
                    "/swagger-ui/index.html",
                    "/swagger-ui.html",
                    "/v3/api-docs",
                    "/v3/api-docs/swagger-config",
                    "/actuator/env",
                    "/actuator/heapdump",
                    "/actuator/configprops",
                    "/actuator/beans",
                    "/actuator/mappings",
                    "/actuator/loggers",
                    "/actuator/threaddump",
                    "/actuator/health/db",
                    "/actuator/health/liveness",
                    "/actuator/health/readiness");

    @Test
    @DisplayName("Swagger, OpenAPI и Actuator закрыты для гостя и администратора, health открыт")
    void documentationAndActuatorAreClosed() throws Exception {
        Account admin = newAdmin();
        Account client = newClient();
        assertEquals(0, db.queryForObject("select count(*) from app_user where email like '%@demo.dymsher'", Integer.class), "no demo accounts in prod");
        for (String path : CLOSED) {
            for (Account who : Arrays.asList(null, client, admin)) {
                Resp r = send("GET", path, who, null);
                String label = path + " as " + (who == null ? "guest" : who.email());
                // Since 51fd698 a signed-in user gets 404 on closed diagnostics (SECURITY-REVIEW R5).
                assertEquals(who == null ? 401 : 404, r.status(), label);
                assertNotNull(r.body(), label + " returns only the error object");
                assertEquals(
                        Set.of("code", "message", "requestId"),
                        fieldNames(r.body()),
                        label);
                for (String leak : List.of("openapi", "swagger", "JWT_SECRET", KEY, TestDatabase.password(), "datasource", "<html"))
                    assertFalse(r.raw().contains(leak), label);
            }
        }
        // The discovery root is refused too, but with 403: the 404 rule of 51fd698 matches only
        // "/actuator/" as a prefix. Tracked as D7 in healthAndDiscoveryRootAnswer404.
        expect(401, send("GET", "/actuator", null, null));
        expect(403, send("GET", "/actuator", client, null));
        assertFalse(send("GET", "/actuator", admin, null).raw().contains("_links"));
        for (Account who : Arrays.asList(null, admin)) {
            Resp health = send("GET", "/actuator/health", who, null);
            assertEquals(200, health.status());
            // SR-DS-05: exactly {"status":"UP"}. Was D6 on e8cdb33 (groups listed), fixed in 51fd698.
            assertEquals("{\"status\":\"UP\"}", health.raw());
        }
        expect(200, send("GET", "/api/points", null, null));
    }

    @Test
    @org.junit.jupiter.api.Tag("known-defect")
    @DisplayName("SECURITY-REVIEW R5 · корень /actuator отвечает вошедшему 404, как остальные диагностические пути")
    void healthAndDiscoveryRootAnswer404() throws Exception {
        expect(404, send("GET", "/actuator", newAdmin(), null));
    }

    static Set<String> fieldNames(tools.jackson.databind.JsonNode node) {
        var names = new TreeSet<String>();
        node.properties().forEach(e -> names.add(e.getKey()));
        return names;
    }

    static String b64(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String hmac(String algorithm, String signingInput) throws Exception {
        var mac = Mac.getInstance(algorithm);
        mac.init(new SecretKeySpec(Base64.getDecoder().decode(KEY), algorithm));
        return b64(mac.doFinal(signingInput.getBytes(StandardCharsets.US_ASCII)));
    }

    @Test
    @DisplayName("SR-DS-15 · alg none, HS512/RS256 на том же ключе, подмена sub и усечённая подпись")
    void forgedTokensAreRejectedWithoutSideEffects() throws Exception {
        Account client = newClient();
        Account admin = newAdmin();
        Account target = newClient();
        String[] parts = client.token().split("\\.");
        ObjectNode claims = (ObjectNode) json.readTree(Base64.getUrlDecoder().decode(parts[1]));
        ObjectNode asAdmin = claims.deepCopy();
        asAdmin.put("sub", String.valueOf(admin.id()));
        String adminPayload = b64(json.writeValueAsBytes(asAdmin));
        String payload = parts[1];

        var forged = new LinkedHashMap<String, String>();
        forged.put("alg none", b64("{\"alg\":\"none\",\"typ\":\"JWT\"}".getBytes()) + "." + adminPayload + ".");
        forged.put("sub replaced, old signature", parts[0] + "." + adminPayload + "." + parts[2]);
        String hs512 = b64("{\"alg\":\"HS512\",\"typ\":\"JWT\"}".getBytes()) + "." + adminPayload;
        forged.put("HS512 with server key", hs512 + "." + hmac("HmacSHA512", hs512));
        String rs256 = b64("{\"alg\":\"RS256\",\"typ\":\"JWT\"}".getBytes()) + "." + adminPayload;
        forged.put("RS256 header, HMAC signature", rs256 + "." + hmac("HmacSHA256", rs256));
        forged.put("truncated signature", parts[0] + "." + payload + "." + parts[2].substring(0, parts[2].length() - 4));
        forged.put("empty signature", parts[0] + "." + payload + ".");
        var stringVersion =
                new SignedJWT(
                        new JWSHeader(JWSAlgorithm.HS256),
                        new JWTClaimsSet.Builder()
                                .issuer("dymsher")
                                .audience("api")
                                .subject(String.valueOf(admin.id()))
                                .claim("ver", "0")
                                .issueTime(Date.from(Instant.now().minusSeconds(5)))
                                .expirationTime(Date.from(Instant.now().plusSeconds(300)))
                                .build());
        stringVersion.sign(new MACSigner(Base64.getDecoder().decode(KEY)));
        forged.put("ver as string", stringVersion.serialize());

        long before = lastAuditId();
        for (var entry : forged.entrySet()) {
            String label = entry.getKey();
            Resp block =
                    send(
                            "POST",
                            "/api/admin/accounts/" + target.id() + "/block",
                            entry.getValue(),
                            Map.of("reason", "Подделка"),
                            Map.of());
            assertEquals(401, block.status(), label);
            assertEquals(401, send("GET", "/api/auth/me", entry.getValue(), null, Map.of()).status(), label);
        }
        assertEquals("ACTIVE", db.queryForObject("select status from app_user where id=?", String.class, target.id()));
        assertEquals(before, lastAuditId(), "no forged operation reached the service");
        expect(200, send("GET", "/api/auth/me", client, null));
        expect(200, send("POST", "/api/admin/accounts/" + target.id() + "/block", admin, Map.of("reason", "Контроль")));
    }
}
