package ru.dobryaki.dymsher.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import ru.dobryaki.dymsher.auth.AccountProvider;
import ru.dobryaki.dymsher.shared.api.ApiErrorWriter;

/** Example bearer tokens select fixed accounts; they are not JWTs. */
public class ExampleBearerFilter extends OncePerRequestFilter {
    private final AccountProvider accounts;
    private final ApiErrorWriter errors;

    public ExampleBearerFilter(AccountProvider accounts, ApiErrorWriter errors) {
        this.accounts = accounts;
        this.errors = errors;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();
        // Public API documentation stays available even if a browser sends a stale token.
        return path.equals("/swagger-ui.html") || path.startsWith("/swagger-ui/")
                || path.equals("/v3/api-docs") || path.startsWith("/v3/api-docs/")
                || path.equals("/v3/api-docs.yaml");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null) {
            var actor = header.regionMatches(true, 0, "Bearer ", 0, 7)
                    ? accounts.actorForToken(header.substring(7).strip()) : java.util.Optional.<ActorContext>empty();
            if (actor.isEmpty()) {
                errors.write(response, HttpStatus.UNAUTHORIZED, "INVALID_DEMO_TOKEN",
                        "Use demo-client, demo-partner, demo-partner-b or demo-admin as a Bearer token.");
                return;
            }
            var principal = actor.get();
            var authentication = UsernamePasswordAuthenticationToken.authenticated(principal, null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + principal.role().name())));
            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
        }
        chain.doFilter(request, response);
    }
}
