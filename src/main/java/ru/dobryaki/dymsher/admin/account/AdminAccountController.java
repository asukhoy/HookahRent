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
    @ApiResponse(responseCode = "200", description = "Fixed operational accounts", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = AdminAccountView.class))))
    @ApiResponse(responseCode = "401", description = "Missing or unknown demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Administrator demo role required", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))

    public java.util.List<AdminAccountView> list(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor) { return accounts.list(actor); }

    @GetMapping("/{accountId}")
    @Operation(summary = "Get an operational demo account", description = "Returns the fixed original account scenario without secrets or bearer tokens.")
    @ApiResponse(responseCode = "200", description = "Fixed operational account", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AdminAccountView.class)))
    @ApiResponse(responseCode = "401", description = "Missing or unknown demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Administrator demo role required", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "400", description = "Invalid request or undocumented field", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Requested catalog or account fixture does not exist", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))

    public AdminAccountView detail(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @Parameter(example = "1") @PathVariable long accountId) {
        return accounts.detail(actor, accountId);
    }

    @PostMapping("/{accountId}/block")
    @Operation(summary = "Simulate account blocking", description = "Requires a nonblank administrative reason. Returns an account and audit preview without changing lists, login, tokens or balances.")
    @ApiResponse(responseCode = "200", description = "Account and audit snapshots", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AdminAccountOperationView.class)))
    @ApiResponse(responseCode = "401", description = "Missing or unknown demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Administrator demo role required", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "400", description = "Invalid request or undocumented field", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Requested catalog or account fixture does not exist", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Existing code or incompatible operational fixture", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))

    public AdminAccountOperationView block(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @Parameter(example = "1") @PathVariable long accountId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = AdminReasonRequest.class), examples = @ExampleObject(value = """
                    {"reason":"Manual review of the demo account."}
                    """))) @RequestBody AdminReasonRequest request) {
        return operations.block(actor, accountId, request);
    }

    @PostMapping("/{accountId}/unblock")
    @Operation(summary = "Simulate account unblocking", description = "Requires a nonblank administrative reason. Returns an account and audit preview without changing lists, login, tokens or balances.")
    @ApiResponse(responseCode = "200", description = "Account and audit snapshots", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AdminAccountOperationView.class)))
    @ApiResponse(responseCode = "401", description = "Missing or unknown demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Administrator demo role required", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "400", description = "Invalid request or undocumented field", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Requested catalog or account fixture does not exist", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Existing code or incompatible operational fixture", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))

    public AdminAccountOperationView unblock(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @Parameter(example = "6") @PathVariable long accountId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = AdminReasonRequest.class), examples = @ExampleObject(value = """
                    {"reason":"Demo review completed."}
                    """))) @RequestBody AdminReasonRequest request) {
        return operations.unblock(actor, accountId, request);
    }

    @PostMapping("/{accountId}/debt/clear")
    @Operation(summary = "Simulate client debt clearance", description = "Requires a nonblank administrative reason. Returns an account and audit preview without changing lists, login, tokens or balances.")
    @ApiResponse(responseCode = "200", description = "Account and audit snapshots", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AdminAccountOperationView.class)))
    @ApiResponse(responseCode = "401", description = "Missing or unknown demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "403", description = "Administrator demo role required", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "400", description = "Invalid request or undocumented field", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Requested catalog or account fixture does not exist", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Existing code or incompatible operational fixture", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))

    public AdminAccountOperationView clearDebt(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @Parameter(example = "1") @PathVariable long accountId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = AdminReasonRequest.class), examples = @ExampleObject(value = """
                    {"reason":"Demo debt cleared by administrator."}
                    """))) @RequestBody AdminReasonRequest request) {
        return operations.clearDebt(actor, accountId, request);
    }
}
