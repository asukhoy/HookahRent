package ru.dobryaki.dymsher.audit;

import java.util.Map;
import java.util.Collections;
import java.util.LinkedHashMap;
import io.swagger.v3.oas.annotations.media.Schema;

/** Internal request to preview an administrator operation's audit record. No event is appended. */
@Schema(description = "Internal audit preview input. Empty before/after objects represent an absent object; snapshot values may be null.")
public record AuditPreviewRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "ACCOUNT_BLOCKED") AuditAction action,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "ACCOUNT") AuditObjectType objectType,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED,
                description = "Public entity code or decimal account ID serialized as a string.", example = "1") String objectCode,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Required administrator explanation.",
                example = "Manual review of the demo account.") String reason,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "{\"status\":\"ACTIVE\"}") Map<String, Object> before,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "{\"status\":\"BLOCKED\"}") Map<String, Object> after) {
    public AuditPreviewRequest {
        before = before == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(before));
        after = after == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(after));
    }
}
