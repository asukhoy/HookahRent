package ru.dobryaki.dymsher.admin;


import io.swagger.v3.oas.annotations.media.Schema;
import ru.dobryaki.dymsher.admin.catalog.AdminPointView;
import ru.dobryaki.dymsher.audit.AuditEventView;

@Schema(description = "Independent administrative result and audit preview; neither snapshot is stored.")
public record AdminPointOperationView(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) AdminPointView point,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) AuditEventView audit) {
}
