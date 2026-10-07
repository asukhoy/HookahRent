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
import ru.dobryaki.dymsher.admin.AdminPointOperationView;

@RestController
@RequestMapping("/api/admin/points")
@Tag(name = "Admin catalog", description = "Simulated catalog management; no changes are saved.")
@SecurityRequirement(name = "exampleBearer")
@ApiResponse(responseCode = "401", description = "Missing or unknown demo token",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
@ApiResponse(responseCode = "403", description = "Administrator demo role required",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
public class AdminPointController {
    private final AdminCatalogService catalog;
    private final AdminOperationsService operations;

    public AdminPointController(AdminCatalogService catalog, AdminOperationsService operations) {
        this.catalog = catalog;
        this.operations = operations;
    }

    @GetMapping
    @Operation(summary = "List administrative demo points")
    @ApiResponse(responseCode = "200", description = "Fixed administrative catalog", content = @Content(mediaType = "application/json", 
            array = @ArraySchema(schema = @Schema(implementation = AdminPointView.class))))
    public List<AdminPointView> list(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor) {
        return catalog.listPoints(actor);
    }

    @GetMapping("/{code}")
    @Operation(summary = "Get an administrative demo point")
    @ApiResponse(responseCode = "200", description = "Administrative point", content = @Content(mediaType = "application/json", 
            schema = @Schema(implementation = AdminPointView.class), examples = @ExampleObject(value = """
                    {"code":"PT-0001","name":"Демо-точка А (кальянная)","address":"ул. Учебная, 1","active":true,"readyKits":2}
                    """)))
    @ApiResponse(responseCode = "404", description = "Requested catalog entry does not exist",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    public AdminPointView detail(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor,
            @Parameter(example = "PT-0001") @PathVariable String code) {
        return catalog.detailPoint(actor, code);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Simulate point creation",
            description = "Returns the submitted values and a dummy audit. Neither object is stored.")
    @ApiResponse(responseCode = "201", description = "Creation and audit snapshots", content = @Content(mediaType = "application/json", 
            schema = @Schema(implementation = AdminPointOperationView.class)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "The catalog code already exists",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    public AdminPointOperationView create(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", 
                    schema = @Schema(implementation = CreatePointRequest.class), examples = @ExampleObject(value = """
                            {"code":"PT-0003","name":"Демо-точка В (кафе)","address":"ул. Примерная, 3","reason":"Открытие точки"}
                            """))) @RequestBody CreatePointRequest request) {
        return operations.createPoint(actor, request);
    }

    @PutMapping("/{code}")
    @Operation(summary = "Simulate point update",
            description = "Returns updated values and a dummy audit. Later queries remain unchanged.")
    @ApiResponse(responseCode = "200", description = "Updated object and audit snapshots", content = @Content(mediaType = "application/json", 
            schema = @Schema(implementation = AdminPointOperationView.class)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Requested catalog entry does not exist",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    public AdminPointOperationView update(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor,
            @Parameter(example = "PT-0001") @PathVariable String code,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", 
                    schema = @Schema(implementation = UpdatePointRequest.class), examples = @ExampleObject(value = """
                            {"name":"Демо-точка А (ремонт)","address":"ул. Учебная, 1","active":false,"reason":"Плановый ремонт"}
                            """))) @RequestBody UpdatePointRequest request) {
        return operations.updatePoint(actor, code, request);
    }
}
