package ru.dobryaki.dymsher;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.slf4j.*;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Order(-200)
class SecurityEvents extends OncePerRequestFilter {
    private final Store db;
    private static final Logger LOG = LoggerFactory.getLogger(SecurityEvents.class);

    SecurityEvents(Store db) {
        this.db = db;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String id = UUID.randomUUID().toString();
        MDC.put("requestId", id);
        response.setHeader("X-Request-ID", id);
        try {
            chain.doFilter(request, response);
        } finally {
            try {
                int status = response.getStatus();
                String uri = request.getRequestURI();
                String actor = MDC.get("actor");
                if (uri.equals("/api/auth/login")
                        || status == 401
                        || status == 403
                        || status == 404
                        || status == 429) {
                    Object pattern =
                            request.getAttribute(
                                    org.springframework.web.servlet.HandlerMapping
                                            .BEST_MATCHING_PATTERN_ATTRIBUTE);
                    String route =
                            pattern == null
                                    ? uri.replaceAll("[^a-zA-Z0-9/_-]", "_")
                                    : pattern.toString();
                    db.update(
                            "insert into security_event(request_id,actor,ip,endpoint,status)"
                                    + " values(?::uuid,?,?,?,?)",
                            id,
                            actor,
                            request.getRemoteAddr(),
                            request.getMethod() + " " + route,
                            status);
                    if (actor != null
                            && status >= 400
                            && !db.list(
                                            "select 1 from security_event where actor=? and"
                                                    + " status>=400 and at_time>now()-interval '5"
                                                    + " minutes' limit 1 offset 9",
                                            actor)
                                    .isEmpty())
                        LOG.warn("Repeated access denial actor={} request={}", actor, id);
                }
            } catch (RuntimeException failure) {
                LOG.error("Security event storage unavailable request={}", id);
            } finally {
                MDC.remove("requestId");
                MDC.remove("actor");
            }
        }
    }
}
