package ru.dobryaki.dymsher.admin.catalog;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.dobryaki.dymsher.admin.AdminOperationsService;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiError;
import ru.dobryaki.dymsher.admin.AdminKitOperationView;
import ru.dobryaki.dymsher.shared.model.KitStatus;

@RestController
@RequestMapping("/api/admin/kits")
@Tag(name = "Admin catalog", description = "Simulated catalog management; no changes are saved.")
@SecurityRequirement(name = "exampleBearer")
@ApiResponse(responseCode = "401", description = "Missing or unknown demo token",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
@ApiResponse(responseCode = "403", description = "Administrator demo role required",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))
public class AdminKitController {
    private final AdminCatalogService catalog;
    private final AdminOperationsService operations;

    public AdminKitController(AdminCatalogService catalog, AdminOperationsService operations) {
        this.catalog = catalog;
        this.operations = operations;
    }

    @GetMapping
    @Operation(summary = "List administrative demo kits")
    @ApiResponse(responseCode = "200", description = "Fixed administrative catalog", content = @Content(mediaType = "application/json",
            array = @ArraySchema(schema = @Schema(implementation = AdminKitView.class)), examples = @ExampleObject(value = """
                    [
                      {"code":"KIT-1181","pointCode":"PT-0001","status":"RESERVED"},
                      {"code":"KIT-1182","pointCode":"PT-0001","status":"READY"},
                      {"code":"KIT-1183","pointCode":"PT-0001","status":"READY"},
                      {"code":"KIT-1191","pointCode":"PT-0001","status":"NEEDS_SANITATION"},
                      {"code":"KIT-1192","pointCode":"PT-0001","status":"REPAIR"},
                      {"code":"KIT-2181","pointCode":"PT-0002","status":"RESERVED"},
                      {"code":"KIT-2183","pointCode":"PT-0002","status":"READY"},
                      {"code":"KIT-9999","pointCode":"PT-0002","status":"RESERVED"},
                      {"code":"KIT-2182","pointCode":null,"status":"IN_RENT"},
                      {"code":"KIT-2192","pointCode":null,"status":"LOST"}
                    ]
                    """)))
    public List<AdminKitView> list(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor) {
        return catalog.listKits(actor);
    }

    @GetMapping("/{code}")
    @Operation(summary = "Get an administrative demo kit")
    @ApiResponse(responseCode = "200", description = "Administrative kit", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = AdminKitView.class), examples = @ExampleObject(value = """
                    {"code":"KIT-1192","pointCode":"PT-0001","status":"REPAIR"}
                    """)))
    @ApiResponse(responseCode = "404", description = "Requested catalog entry does not exist",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"The requested resource is unavailable.\"}")))
    public AdminKitView detail(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor,
            @Parameter(example = "KIT-1192") @PathVariable String code) {
        return catalog.detailKit(actor, code);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Simulate kit creation",
            description = "Returns the submitted values and a dummy audit. Neither object is stored.")
    @ApiResponse(responseCode = "201", description = "Creation and audit snapshots", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = AdminKitOperationView.class), examples = @ExampleObject(value = """
                    {
                      "kit": {
                        "code": "KIT-3001",
                        "pointCode": "PT-0002",
                        "status": "NEEDS_SANITATION"
                      },
                      "audit": {
                        "id": 7003,
                        "occurredAt": "2026-01-16T10:00:00Z",
                        "actorId": 3,
                        "action": "KIT_CREATED",
                        "objectType": "KIT",
                        "objectCode": "KIT-3001",
                        "reason": "Прием нового комплекта",
                        "before": {},
                        "after": {"code":"KIT-3001","pointCode":"PT-0002","status":"NEEDS_SANITATION"}
                      }
                    }
                    """)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"code is required.\"}")))
    @ApiResponse(responseCode = "404", description = "Requested point does not exist",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"The requested resource is unavailable.\"}")))
    @ApiResponse(responseCode = "409", description = "The catalog code already exists",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"DUPLICATE_CODE\",\"message\":\"An example kit with this code already exists.\"}")))
    public AdminKitOperationView create(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = CreateKitRequest.class), examples = @ExampleObject(value = """
                            {"code":"KIT-3001","pointCode":"PT-0002","reason":"Прием нового комплекта"}
                            """))) @RequestBody CreateKitRequest request) {
        return operations.createKit(actor, request);
    }

    @PutMapping("/{code}")
    @Operation(summary = "Simulate kit update",
            description = "Returns updated values and a dummy audit. Later queries remain unchanged.")
    @ApiResponse(responseCode = "200", description = "Updated object and audit snapshots", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = AdminKitOperationView.class), examples = @ExampleObject(value = """
                    {
                      "kit": {
                        "code": "KIT-1192",
                        "pointCode": "PT-0001",
                        "status": "READY"
                      },
                      "audit": {
                        "id": 7004,
                        "occurredAt": "2026-01-16T10:00:00Z",
                        "actorId": 3,
                        "action": "KIT_UPDATED",
                        "objectType": "KIT",
                        "objectCode": "KIT-1192",
                        "reason": "Ремонт завершен",
                        "before": {"code":"KIT-1192","pointCode":"PT-0001","status":"REPAIR"},
                        "after": {"code":"KIT-1192","pointCode":"PT-0001","status":"READY"}
                      }
                    }
                    """)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"status is required.\"}")))
    @ApiResponse(responseCode = "404", description = "Requested catalog entry does not exist",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"The requested resource is unavailable.\"}")))
    @ApiResponse(responseCode = "409", description = "Only local READY, NEEDS_SANITATION or REPAIR kits can be managed",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_KIT_STATE\",\"message\":\"Only local READY, NEEDS_SANITATION or REPAIR examples can be managed with these statuses.\"}")))
    public AdminKitOperationView update(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor,
            @Parameter(example = "KIT-1192") @PathVariable String code,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = UpdateKitRequest.class), examples = @ExampleObject(value = """
                            {"status":"READY","reason":"Ремонт завершен"}
                            """))) @RequestBody UpdateKitRequest request) {
        return operations.updateKit(actor, code, request);
    }

    @GetMapping("/repair")
    @Operation(summary = "List demo kits awaiting repair")
    @ApiResponse(responseCode = "200", description = "Fixed repair kit list", content = @Content(mediaType = "application/json",
            array = @ArraySchema(schema = @Schema(implementation = AdminKitView.class)), examples = @ExampleObject(value = """
                    [
                      {"code":"KIT-1192","pointCode":"PT-0001","status":"REPAIR"}
                    ]
                    """)))
    public List<AdminKitView> repair(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor) {
        return catalog.listKits(actor).stream().filter(kit -> kit.status() == KitStatus.REPAIR).toList();
    }
}
