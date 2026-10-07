package ru.dobryaki.dymsher.audit;

import java.time.Instant;
import java.util.Map;
import java.util.Collections;
import java.util.LinkedHashMap;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Fixed audit snapshot for a simulated administrative operation. Its ID and UTC time are fixtures, not a persisted event.")
public record AuditEventView(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "7009") long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, type = "string", format = "date-time", example = "2026-01-16T10:00:00Z") Instant occurredAt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Administrator account ID.", example = "3") long actorId,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "ACCOUNT_BLOCKED") AuditAction action,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "ACCOUNT") AuditObjectType objectType,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Public entity code or decimal account ID serialized as a string.", example = "1") String objectCode,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Required administrator explanation.",
                example = "Manual review of the demo account.") String reason,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Affected values before the preview; empty for creation. Values may be null.",
                example = "{\"status\":\"ACTIVE\"}") Map<String, Object> before,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Affected values after the preview. Values may be null.",
                example = "{\"status\":\"BLOCKED\"}") Map<String, Object> after) {
    public AuditEventView {
        before = before == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(before));
        after = after == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(after));
    }
}
