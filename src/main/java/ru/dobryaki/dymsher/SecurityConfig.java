package ru.dobryaki.dymsher;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;

import java.time.*;
import java.util.*;

import javax.crypto.spec.SecretKeySpec;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
final class SecurityConfig {
    private final SecretKeySpec key;

    SecurityConfig(@Value("${JWT_SECRET}") String secret) {
        byte[] bytes = Base64.getDecoder().decode(secret);
        if (bytes.length < 32) throw new IllegalArgumentException("JWT_SECRET requires 256 bits");
        key = new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    BCryptPasswordEncoder passwords() {
        return new BCryptPasswordEncoder(11);
    }

    @Bean
    JwtEncoder encoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    OpenAPI docs() {
        return new OpenAPI()
                .info(
                        new Info()
                                .title("ДымШер · API аренды")
                                .version("1.0")
                                .description(
                                        "POST /api/auth/login → accessToken → Authorize (без"
                                                + " Bearer). Для смены роли выйдите через Logout и"
                                                + " вставьте новый токен."))
                .components(
                        new Components()
                                .addSecuritySchemes(
                                        "JWT",
                                        new SecurityScheme()
                                                .type(SecurityScheme.Type.HTTP)
                                                .scheme("bearer")))
                .addSecurityItem(new SecurityRequirement().addList("JWT"));
    }

    @Bean
    SecurityFilterChain security(
            HttpSecurity http,
            Store store,
            org.springframework.core.env.Environment env,
            ru.dobryaki.dymsher.shared.api.ApiErrorWriter writer)
            throws Exception {
        var decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        new JwtIssuerValidator("dymsher"),
                        new JwtTimestampValidator(Duration.ZERO),
                        jwt ->
                                jwt.getAudience() != null
                                                && jwt.getAudience().contains("api")
                                                && jwt.getExpiresAt() != null
                                                && jwt.getIssuedAt() != null
                                                && !jwt.getIssuedAt().isAfter(Instant.now())
                                                && !jwt.getExpiresAt()
                                                        .isAfter(
                                                                jwt.getIssuedAt().plusSeconds(3600))
                                                && jwt.getSubject() != null
                                                && jwt.getSubject().matches("[0-9]{1,18}")
                                                && jwt.getClaim("ver") instanceof Number
                                        ? OAuth2TokenValidatorResult.success()
                                        : OAuth2TokenValidatorResult.failure(
                                                new OAuth2Error("invalid_token"))));
        org.springframework.security.web.AuthenticationEntryPoint unauth =
                (req, res, e) ->
                        writer.write(
                                res,
                                org.springframework.http.HttpStatus.UNAUTHORIZED,
                                "UNAUTHORIZED",
                                "Войдите заново");
        org.springframework.security.web.access.AccessDeniedHandler denied =
                (req, res, e) -> {
                    String path = req.getServletPath();
                    if (path.startsWith("/actuator/") || path.startsWith("/swagger-ui")
                            || path.startsWith("/v3/api-docs")) {
                        writer.write(res, org.springframework.http.HttpStatus.NOT_FOUND,
                                "NOT_FOUND", "Ресурс не найден");
                        return;
                    }
                    writer.write(
                                res,
                                org.springframework.http.HttpStatus.FORBIDDEN,
                                "FORBIDDEN",
                                "Доступ запрещён");
                };
        return http.headers(
                        h ->
                                h.contentSecurityPolicy(
                                        csp ->
                                                csp.policyDirectives(
                                                        "default-src 'none'; script-src 'self';"
                                                            + " style-src 'self'; connect-src"
                                                            + " 'self'; img-src 'self' data:;"
                                                            + " font-src 'self'; base-uri 'none';"
                                                            + " frame-ancestors 'none'; form-action"
                                                            + " 'self'; object-src 'none'")))
                .exceptionHandling(
                        h -> h.authenticationEntryPoint(unauth).accessDeniedHandler(denied))
                .csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(
                        a ->
                                a.requestMatchers(
                                                "/swagger-ui/**",
                                                "/swagger-ui.html",
                                                "/v3/api-docs/**")
                                        .access(
                                                (auth, ctx) ->
                                                        new org.springframework.security
                                                                .authorization
                                                                .AuthorizationDecision(
                                                                env.matchesProfiles("dev")
                                                                        && !env.matchesProfiles(
                                                                                "prod")))
                                        .requestMatchers(
                                                "/error",
                                                "/actuator/health",
                                                "/api/auth/login",
                                                "/api/auth/register",
                                                "/api/points",
                                                "/api/tariffs")
                                        .permitAll()
                                        .requestMatchers("/api/admin/**")
                                        .hasRole("ADMIN")
                                        .requestMatchers("/api/partner/**")
                                        .hasAnyRole("PARTNER", "ADMIN")
                                        .requestMatchers("/api/auth/me")
                                        .authenticated()
                                        .requestMatchers(
                                                "/api/bookings/**",
                                                "/api/rentals/**",
                                                "/api/disputes/**")
                                        .hasRole("CLIENT")
                                        .anyRequest()
                                        .denyAll())
                .oauth2ResourceServer(
                        o ->
                                o.authenticationEntryPoint(unauth)
                                        .accessDeniedHandler(denied)
                                        .jwt(
                                                j ->
                                                        j.decoder(decoder)
                                                                .jwtAuthenticationConverter(
                                                                        jwt ->
                                                                                principal(
                                                                                        jwt,
                                                                                        store))))
                .build();
    }

    private UsernamePasswordAuthenticationToken principal(Jwt jwt, Store store) {
        var rows =
                store.list(
                        "select role,token_version from app_user where id=? and status='ACTIVE' and"
                                + " token_version=?",
                        Long.valueOf(jwt.getSubject()),
                        ((Number) jwt.getClaim("ver")).longValue());
        if (rows.isEmpty())
            throw new org.springframework.security.oauth2.server.resource
                    .InvalidBearerTokenException("Revoked");
        var row = rows.getFirst();
        var auth =
                UsernamePasswordAuthenticationToken.authenticated(
                        jwt.getSubject(),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + row.get("role"))));
        auth.setDetails(row.get("token_version"));
        org.slf4j.MDC.put("actor", jwt.getSubject());
        return auth;
    }
}
