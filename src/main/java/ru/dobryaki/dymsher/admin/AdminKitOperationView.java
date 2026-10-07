package ru.dobryaki.dymsher.admin;


import io.swagger.v3.oas.annotations.media.Schema;
import ru.dobryaki.dymsher.admin.catalog.AdminKitView;
import ru.dobryaki.dymsher.audit.AuditEventView;

@Schema(description = "Independent administrative result and audit preview; neither snapshot is stored.")
public record AdminKitOperationView(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) AdminKitView kit,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) AuditEventView audit) {
}
