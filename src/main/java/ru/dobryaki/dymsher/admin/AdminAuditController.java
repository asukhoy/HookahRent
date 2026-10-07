package ru.dobryaki.dymsher.admin;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiError;

import ru.dobryaki.dymsher.audit.AuditEventView;
import ru.dobryaki.dymsher.audit.AuditService;

@RestController
@RequestMapping("/api/admin/audit-events")
@Tag(name = "Admin audit", description = "Fixed sample administrative records; command previews are not appended to this list.")
@SecurityRequirement(name = "exampleBearer")
public class AdminAuditController {
    private final AuditService audit;
    public AdminAuditController(AuditService audit) { this.audit = audit; }

    @GetMapping
    @Operation(summary = "List sample administrative audit events", description = "Includes UTC time, actor, action, object, before/after snapshots and reason. This is a dummy provider without permanent or append-only storage.")
    @ApiResponse(responseCode = "200", description = "Fixed sample administrative audit events", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = AuditEventView.class)), examples = @ExampleObject(value = """
                    [{"id":7009,"occurredAt":"2026-01-16T10:00:00Z","actorId":3,"action":"ACCOUNT_BLOCKED","objectType":"ACCOUNT","objectCode":"1","reason":"Manual review of the demo account.","before":{"status":"ACTIVE"},"after":{"status":"BLOCKED"}}]
                    """)))
    @ApiResponse(responseCode = "401", description = "Missing or unknown demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    @ApiResponse(responseCode = "403", description = "Administrator demo role required", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))

    public java.util.List<AuditEventView> list(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor) { return audit.list(actor); }
}
