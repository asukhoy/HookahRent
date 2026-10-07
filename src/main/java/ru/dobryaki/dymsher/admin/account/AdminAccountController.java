package ru.dobryaki.dymsher.admin.account;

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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiError;

import ru.dobryaki.dymsher.admin.AdminAccountOperationView;
import ru.dobryaki.dymsher.admin.AdminOperationsService;

@RestController
@RequestMapping("/api/admin/accounts")
@Tag(name = "Admin accounts", description = "Operational account fixtures; blocking and debt commands are previews without token revocation or persistence.")
@SecurityRequirement(name = "exampleBearer")
public class AdminAccountController {
    private final AdminAccountService accounts;
    private final AdminOperationsService operations;
    public AdminAccountController(AdminAccountService accounts, AdminOperationsService operations) {
        this.accounts = accounts;
        this.operations = operations;
    }

    @GetMapping
    @Operation(summary = "List administrative demo accounts", description = "Includes the independent debtor id 1 and blocked client id 6. Contacts originate from demo identities; command previews do not affect login.")
    @ApiResponse(responseCode = "200", description = "Fixed operational accounts", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = AdminAccountView.class)), examples = @ExampleObject(value = """
                    [
                      {"id":1,"email":"client@demo.dymsher","phone":"+70000000001","role":"CLIENT","status":"ACTIVE","adultConfirmed":true,"hasDebt":true,"partnerPointCode":null},
                      {"id":2,"email":"partner@demo.dymsher","phone":"+70000000002","role":"PARTNER","status":"ACTIVE","adultConfirmed":true,"hasDebt":false,"partnerPointCode":"PT-0001"},
                      {"id":3,"email":"admin@demo.dymsher","phone":"+70000000003","role":"ADMIN","status":"ACTIVE","adultConfirmed":true,"hasDebt":false,"partnerPointCode":null},
                      {"id":4,"email":"partner-b@demo.dymsher","phone":"+70000000004","role":"PARTNER","status":"ACTIVE","adultConfirmed":true,"hasDebt":false,"partnerPointCode":"PT-0002"},
                      {"id":6,"email":"blocked-client@demo.dymsher","phone":"+70000000006","role":"CLIENT","status":"BLOCKED","adultConfirmed":true,"hasDebt":false,"partnerPointCode":null}
                    ]
                    """)))
    @ApiResponse(responseCode = "401", description = "Missing or unknown demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    @ApiResponse(responseCode = "403", description = "Administrator demo role required", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))

    public java.util.List<AdminAccountView> list(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor) { return accounts.list(actor); }

    @GetMapping("/{accountId}")
    @Operation(summary = "Get an operational demo account", description = "Returns the fixed original account scenario without secrets or bearer tokens.")
    @ApiResponse(responseCode = "200", description = "Fixed operational account", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AdminAccountView.class), examples = @ExampleObject(value = """
                    {
                      "id": 1,
                      "email": "client@demo.dymsher",
                      "phone": "+70000000001",
                      "role": "CLIENT",
                      "status": "ACTIVE",
                      "adultConfirmed": true,
                      "hasDebt": true,
                      "partnerPointCode": null
                    }
                    """)))
    @ApiResponse(responseCode = "401", description = "Missing or unknown demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    @ApiResponse(responseCode = "403", description = "Administrator demo role required", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))
    @ApiResponse(responseCode = "400", description = "Invalid request or undocumented field", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"Use the documented parameter format.\"}")))
    @ApiResponse(responseCode = "404", description = "Requested catalog or account fixture does not exist", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"The requested resource is unavailable.\"}")))

    public AdminAccountView detail(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @Parameter(example = "1") @PathVariable long accountId) {
        return accounts.detail(actor, accountId);
    }

    @PostMapping("/{accountId}/block")
    @Operation(summary = "Simulate account blocking", description = "Requires a nonblank administrative reason. Returns an account and audit preview without changing lists, login, tokens or balances.")
    @ApiResponse(responseCode = "200", description = "Account and audit snapshots", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AdminAccountOperationView.class), examples = @ExampleObject(value = """
                    {
                      "account": {
                        "id": 1,
                        "email": "client@demo.dymsher",
                        "phone": "+70000000001",
                        "role": "CLIENT",
                        "status": "BLOCKED",
                        "adultConfirmed": true,
                        "hasDebt": true,
                        "partnerPointCode": null
                      },
                      "audit": {
                        "id": 7009,
                        "occurredAt": "2026-01-16T10:00:00Z",
                        "actorId": 3,
                        "action": "ACCOUNT_BLOCKED",
                        "objectType": "ACCOUNT",
                        "objectCode": "1",
                        "reason": "Manual review of the demo account.",
                        "before": {"id":1,"role":"CLIENT","status":"ACTIVE","hasDebt":true,"partnerPointCode":null},
                        "after": {"id":1,"role":"CLIENT","status":"BLOCKED","hasDebt":true,"partnerPointCode":null}
                      }
                    }
                    """)))
    @ApiResponse(responseCode = "401", description = "Missing or unknown demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    @ApiResponse(responseCode = "403", description = "Administrator demo role required", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))
    @ApiResponse(responseCode = "400", description = "Invalid request or undocumented field", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"reason is required.\"}")))
    @ApiResponse(responseCode = "404", description = "Requested catalog or account fixture does not exist", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"The requested resource is unavailable.\"}")))
    @ApiResponse(responseCode = "409", description = "Existing code or incompatible operational fixture", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_ACCOUNT_STATE\",\"message\":\"Only an ACTIVE fixture can be blocked.\"}")))

    public AdminAccountOperationView block(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @Parameter(example = "1") @PathVariable long accountId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = AdminReasonRequest.class), examples = @ExampleObject(value = """
                    {"reason":"Manual review of the demo account."}
                    """))) @RequestBody AdminReasonRequest request) {
        return operations.block(actor, accountId, request);
    }

    @PostMapping("/{accountId}/unblock")
    @Operation(summary = "Simulate account unblocking", description = "Requires a nonblank administrative reason. Returns an account and audit preview without changing lists, login, tokens or balances.")
    @ApiResponse(responseCode = "200", description = "Account and audit snapshots", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AdminAccountOperationView.class), examples = @ExampleObject(value = """
                    {
                      "account": {
                        "id": 6,
                        "email": "blocked-client@demo.dymsher",
                        "phone": "+70000000006",
                        "role": "CLIENT",
                        "status": "ACTIVE",
                        "adultConfirmed": true,
                        "hasDebt": false,
                        "partnerPointCode": null
                      },
                      "audit": {
                        "id": 7010,
                        "occurredAt": "2026-01-16T10:00:00Z",
                        "actorId": 3,
                        "action": "ACCOUNT_UNBLOCKED",
                        "objectType": "ACCOUNT",
                        "objectCode": "6",
                        "reason": "Demo review completed.",
                        "before": {"id":6,"role":"CLIENT","status":"BLOCKED","hasDebt":false,"partnerPointCode":null},
                        "after": {"id":6,"role":"CLIENT","status":"ACTIVE","hasDebt":false,"partnerPointCode":null}
                      }
                    }
                    """)))
    @ApiResponse(responseCode = "401", description = "Missing or unknown demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    @ApiResponse(responseCode = "403", description = "Administrator demo role required", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))
    @ApiResponse(responseCode = "400", description = "Invalid request or undocumented field", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"reason is required.\"}")))
    @ApiResponse(responseCode = "404", description = "Requested catalog or account fixture does not exist", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"The requested resource is unavailable.\"}")))
    @ApiResponse(responseCode = "409", description = "Existing code or incompatible operational fixture", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_ACCOUNT_STATE\",\"message\":\"Only a BLOCKED fixture can be unblocked.\"}")))

    public AdminAccountOperationView unblock(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @Parameter(example = "6") @PathVariable long accountId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = AdminReasonRequest.class), examples = @ExampleObject(value = """
                    {"reason":"Demo review completed."}
                    """))) @RequestBody AdminReasonRequest request) {
        return operations.unblock(actor, accountId, request);
    }

    @PostMapping("/{accountId}/debt/clear")
    @Operation(summary = "Simulate client debt clearance", description = "Requires a nonblank administrative reason. Returns an account and audit preview without changing lists, login, tokens or balances.")
    @ApiResponse(responseCode = "200", description = "Account and audit snapshots", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AdminAccountOperationView.class), examples = @ExampleObject(value = """
                    {
                      "account": {
                        "id": 1,
                        "email": "client@demo.dymsher",
                        "phone": "+70000000001",
                        "role": "CLIENT",
                        "status": "ACTIVE",
                        "adultConfirmed": true,
                        "hasDebt": false,
                        "partnerPointCode": null
                      },
                      "audit": {
                        "id": 7011,
                        "occurredAt": "2026-01-16T10:00:00Z",
                        "actorId": 3,
                        "action": "DEBT_CLEARED",
                        "objectType": "ACCOUNT",
                        "objectCode": "1",
                        "reason": "Demo debt cleared by administrator.",
                        "before": {"id":1,"role":"CLIENT","status":"ACTIVE","hasDebt":true,"partnerPointCode":null},
                        "after": {"id":1,"role":"CLIENT","status":"ACTIVE","hasDebt":false,"partnerPointCode":null}
                      }
                    }
                    """)))
    @ApiResponse(responseCode = "401", description = "Missing or unknown demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    @ApiResponse(responseCode = "403", description = "Administrator demo role required", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))
    @ApiResponse(responseCode = "400", description = "Invalid request or undocumented field", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"reason is required.\"}")))
    @ApiResponse(responseCode = "404", description = "Requested catalog or account fixture does not exist", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"The requested resource is unavailable.\"}")))
    @ApiResponse(responseCode = "409", description = "Existing code or incompatible operational fixture", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_ACCOUNT_STATE\",\"message\":\"Debt clearance requires a CLIENT account with an outstanding simulated debt.\"}")))

    public AdminAccountOperationView clearDebt(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @Parameter(example = "1") @PathVariable long accountId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = AdminReasonRequest.class), examples = @ExampleObject(value = """
                    {"reason":"Demo debt cleared by administrator."}
                    """))) @RequestBody AdminReasonRequest request) {
        return operations.clearDebt(actor, accountId, request);
    }
}
