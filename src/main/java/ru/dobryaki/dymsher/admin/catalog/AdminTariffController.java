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
import ru.dobryaki.dymsher.admin.AdminTariffOperationView;

@RestController
@RequestMapping("/api/admin/tariffs")
@Tag(name = "Admin catalog", description = "Simulated catalog management; no changes are saved.")
@SecurityRequirement(name = "exampleBearer")
@ApiResponse(responseCode = "401", description = "Missing or unknown demo token",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
@ApiResponse(responseCode = "403", description = "Administrator demo role required",
        content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))
public class AdminTariffController {
    private final AdminCatalogService catalog;
    private final AdminOperationsService operations;

    public AdminTariffController(AdminCatalogService catalog, AdminOperationsService operations) {
        this.catalog = catalog;
        this.operations = operations;
    }

    @GetMapping
    @Operation(summary = "List administrative demo tariffs")
    @ApiResponse(responseCode = "200", description = "Fixed administrative catalog", content = @Content(mediaType = "application/json",
            array = @ArraySchema(schema = @Schema(implementation = AdminTariffView.class)), examples = @ExampleObject(value = """
                    [
                      {"code":"TF-DEMO","name":"Демонстрационный тариф","currency":"RUB","hourlyRate":150.0,"costCap":1500.0,"maxDurationHours":24,"lossFee":10000.0,"lateReturnFee":500.0,"active":true}
                    ]
                    """)))
    public List<AdminTariffView> list(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor) {
        return catalog.listTariffs(actor);
    }

    @GetMapping("/{code}")
    @Operation(summary = "Get an administrative demo tariff")
    @ApiResponse(responseCode = "200", description = "Administrative tariff", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = AdminTariffView.class), examples = @ExampleObject(value = """
                    {"code":"TF-DEMO","name":"Демонстрационный тариф","currency":"RUB","hourlyRate":150.00,"costCap":1500.00,"maxDurationHours":24,"lossFee":10000.00,"lateReturnFee":500.00,"active":true}
                    """)))
    @ApiResponse(responseCode = "404", description = "Requested catalog entry does not exist",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"The requested resource is unavailable.\"}")))
    public AdminTariffView detail(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor,
            @Parameter(example = "TF-DEMO") @PathVariable String code) {
        return catalog.detailTariff(actor, code);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Simulate tariff creation",
            description = "Returns the submitted values and a dummy audit. Neither object is stored.")
    @ApiResponse(responseCode = "201", description = "Creation and audit snapshots", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = AdminTariffOperationView.class), examples = @ExampleObject(value = """
                    {
                      "tariff": {
                        "code": "TF-NEW",
                        "name": "Новый демонстрационный тариф",
                        "currency": "RUB",
                        "hourlyRate": 200.0,
                        "costCap": 2000.0,
                        "maxDurationHours": 24,
                        "lossFee": 10000.0,
                        "lateReturnFee": 500.0,
                        "active": true
                      },
                      "audit": {
                        "id": 7005,
                        "occurredAt": "2026-01-16T10:00:00Z",
                        "actorId": 3,
                        "action": "TARIFF_CREATED",
                        "objectType": "TARIFF",
                        "objectCode": "TF-NEW",
                        "reason": "Добавление тарифа",
                        "before": {},
                        "after": {"code":"TF-NEW","name":"Новый демонстрационный тариф","currency":"RUB","hourlyRate":200.0,"costCap":2000.0,"maxDurationHours":24,"lossFee":10000.0,"lateReturnFee":500.0,"active":true}
                      }
                    }
                    """)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"code is required.\"}")))
    @ApiResponse(responseCode = "409", description = "The catalog code already exists",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"DUPLICATE_CODE\",\"message\":\"An example tariff with this code already exists.\"}")))
    public AdminTariffOperationView create(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = CreateTariffRequest.class), examples = @ExampleObject(value = """
                            {"code":"TF-NEW","name":"Новый демонстрационный тариф","currency":"RUB","hourlyRate":200.00,"costCap":2000.00,"maxDurationHours":24,"lossFee":10000.00,"lateReturnFee":500.00,"reason":"Добавление тарифа"}
                            """))) @RequestBody CreateTariffRequest request) {
        return operations.createTariff(actor, request);
    }

    @PutMapping("/{code}")
    @Operation(summary = "Simulate tariff update",
            description = "Returns updated values and a dummy audit. Later queries remain unchanged.")
    @ApiResponse(responseCode = "200", description = "Updated object and audit snapshots", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = AdminTariffOperationView.class), examples = @ExampleObject(value = """
                    {
                      "tariff": {
                        "code": "TF-DEMO",
                        "name": "Демонстрационный тариф (архив)",
                        "currency": "RUB",
                        "hourlyRate": 150.0,
                        "costCap": 1500.0,
                        "maxDurationHours": 24,
                        "lossFee": 10000.0,
                        "lateReturnFee": 500.0,
                        "active": false
                      },
                      "audit": {
                        "id": 7006,
                        "occurredAt": "2026-01-16T10:00:00Z",
                        "actorId": 3,
                        "action": "TARIFF_UPDATED",
                        "objectType": "TARIFF",
                        "objectCode": "TF-DEMO",
                        "reason": "Вывод тарифа из каталога",
                        "before": {"code":"TF-DEMO","name":"Демонстрационный тариф","currency":"RUB","hourlyRate":150.0,"costCap":1500.0,"maxDurationHours":24,"lossFee":10000.0,"lateReturnFee":500.0,"active":true},
                        "after": {"code":"TF-DEMO","name":"Демонстрационный тариф (архив)","currency":"RUB","hourlyRate":150.0,"costCap":1500.0,"maxDurationHours":24,"lossFee":10000.0,"lateReturnFee":500.0,"active":false}
                      }
                    }
                    """)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"name is required.\"}")))
    @ApiResponse(responseCode = "404", description = "Requested catalog entry does not exist",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"The requested resource is unavailable.\"}")))
    public AdminTariffOperationView update(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor,
            @Parameter(example = "TF-DEMO") @PathVariable String code,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json",
                    schema = @Schema(implementation = UpdateTariffRequest.class), examples = @ExampleObject(value = """
                            {"name":"Демонстрационный тариф (архив)","currency":"RUB","hourlyRate":150.00,"costCap":1500.00,"maxDurationHours":24,"lossFee":10000.00,"lateReturnFee":500.00,"active":false,"reason":"Вывод тарифа из каталога"}
                            """))) @RequestBody UpdateTariffRequest request) {
        return operations.updateTariff(actor, code, request);
    }
}
