package ru.dobryaki.dymsher.audit;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Dummy audit boundary. Commands return independent previews without appending records. */
@Component
public class AuditProvider {
    private static final Instant DEMO_TIME = Instant.parse("2026-01-16T10:00:00Z");

    public List<AuditEventView> list() {
        return List.of(new AuditEventView(7009, DEMO_TIME, 3, AuditAction.ACCOUNT_BLOCKED,
                AuditObjectType.ACCOUNT, "1", "Manual review of the demo account.",
                Map.of("status", "ACTIVE"), Map.of("status", "BLOCKED")));
    }

    public AuditEventView preview(long actorId, AuditPreviewRequest request) {
        return new AuditEventView(previewId(request.action()), DEMO_TIME, actorId, request.action(),
                request.objectType(), request.objectCode(), request.reason(), request.before(), request.after());
    }

    private static long previewId(AuditAction action) {
        return switch (action) {
            case POINT_CREATED -> 7001;
            case POINT_UPDATED -> 7002;
            case KIT_CREATED -> 7003;
            case KIT_UPDATED -> 7004;
            case TARIFF_CREATED -> 7005;
            case TARIFF_UPDATED -> 7006;
            case PARTNER_CREATED -> 7007;
            case PARTNER_ASSIGNED -> 7008;
            case ACCOUNT_BLOCKED -> 7009;
            case ACCOUNT_UNBLOCKED -> 7010;
            case DEBT_CLEARED -> 7011;
        };
    }
}
