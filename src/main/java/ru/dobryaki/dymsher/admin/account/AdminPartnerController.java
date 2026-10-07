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
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiError;

import ru.dobryaki.dymsher.admin.AdminAccountOperationView;
import ru.dobryaki.dymsher.admin.AdminOperationsService;
import ru.dobryaki.dymsher.shared.model.Role;

@RestController
@RequestMapping("/api/admin/partners")
@Tag(name = "Admin partners", description = "Partner creation and point-assignment previews using account and point feature providers.")
@SecurityRequirement(name = "exampleBearer")
public class AdminPartnerController {
    private final AdminAccountService accounts;
    private final AdminOperationsService operations;
    public AdminPartnerController(AdminAccountService accounts, AdminOperationsService operations) {
        this.accounts = accounts;
        this.operations = operations;
    }

    @GetMapping
    @Operation(summary = "List administrative demo partners", description = "Filters fixed operational accounts. A created partner preview is not added to this list and cannot log in.")
    @ApiResponse(responseCode = "200", description = "Fixed operational partners", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = AdminAccountView.class)), examples = @ExampleObject(value = """
                    [
                      {"id":2,"email":"partner@demo.dymsher","phone":"+70000000002","role":"PARTNER","status":"ACTIVE","adultConfirmed":true,"hasDebt":false,"partnerPointCode":"PT-0001"},
                      {"id":4,"email":"partner-b@demo.dymsher","phone":"+70000000004","role":"PARTNER","status":"ACTIVE","adultConfirmed":true,"hasDebt":false,"partnerPointCode":"PT-0002"}
                    ]
                    """)))
    @ApiResponse(responseCode = "401", description = "Missing or unknown demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    @ApiResponse(responseCode = "403", description = "Administrator demo role required", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))

    public java.util.List<AdminAccountView> list(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor) {
        return accounts.list(actor).stream().filter(account -> account.role() == Role.PARTNER).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Simulate partner creation", description = "Produces partner id 5 with an existing point assignment; role and status are selected by the stub. No authentication identity or account is saved.")
    @ApiResponse(responseCode = "201", description = "Partner and audit snapshots", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AdminAccountOperationView.class), examples = @ExampleObject(value = """
                    {
                      "account": {
                        "id": 5,
                        "email": "partner-c@demo.dymsher",
                        "phone": "+70000000005",
                        "role": "PARTNER",
                        "status": "ACTIVE",
                        "adultConfirmed": true,
                        "hasDebt": false,
                        "partnerPointCode": "PT-0001"
                      },
                      "audit": {
                        "id": 7007,
                        "occurredAt": "2026-01-16T10:00:00Z",
                        "actorId": 3,
                        "action": "PARTNER_CREATED",
                        "objectType": "ACCOUNT",
                        "objectCode": "5",
                        "reason": "Additional demo partner.",
                        "before": {},
                        "after": {"id":5,"role":"PARTNER","status":"ACTIVE","hasDebt":false,"partnerPointCode":"PT-0001"}
                      }
                    }
                    """)))
    @ApiResponse(responseCode = "401", description = "Missing or unknown demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    @ApiResponse(responseCode = "403", description = "Administrator demo role required", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))
    @ApiResponse(responseCode = "400", description = "Invalid request or undocumented field", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"email is required.\"}")))
    @ApiResponse(responseCode = "404", description = "Requested catalog or account fixture does not exist", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"The requested resource is unavailable.\"}")))
    @ApiResponse(responseCode = "409", description = "Existing code or incompatible operational fixture", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCOUNT_ALREADY_EXISTS\",\"message\":\"The email belongs to an existing example account.\"}")))

    public AdminAccountOperationView create(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = CreatePartnerRequest.class), examples = @ExampleObject(value = """
                    {"email":"partner-c@demo.dymsher","phone":"+70000000005","partnerPointCode":"PT-0001","reason":"Additional demo partner."}
                    """))) @RequestBody CreatePartnerRequest request) {
        return operations.createPartner(actor, request);
    }

    @PutMapping("/{partnerId}/point")
    @Operation(summary = "Simulate partner point assignment", description = "Uses an existing partner and point. Example: partner id 2 moves from PT-0001 to PT-0002 in this response only; the demo token remains assigned to its original point.")
    @ApiResponse(responseCode = "200", description = "Assigned partner and audit snapshots", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AdminAccountOperationView.class), examples = @ExampleObject(value = """
                    {
                      "account": {
                        "id": 2,
                        "email": "partner@demo.dymsher",
                        "phone": "+70000000002",
                        "role": "PARTNER",
                        "status": "ACTIVE",
                        "adultConfirmed": true,
                        "hasDebt": false,
                        "partnerPointCode": "PT-0002"
                      },
                      "audit": {
                        "id": 7008,
                        "occurredAt": "2026-01-16T10:00:00Z",
                        "actorId": 3,
                        "action": "PARTNER_ASSIGNED",
                        "objectType": "ACCOUNT",
                        "objectCode": "2",
                        "reason": "Demo partner assignment.",
                        "before": {"id":2,"role":"PARTNER","status":"ACTIVE","hasDebt":false,"partnerPointCode":"PT-0001"},
                        "after": {"id":2,"role":"PARTNER","status":"ACTIVE","hasDebt":false,"partnerPointCode":"PT-0002"}
                      }
                    }
                    """)))
    @ApiResponse(responseCode = "401", description = "Missing or unknown demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    @ApiResponse(responseCode = "403", description = "Administrator demo role required", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))
    @ApiResponse(responseCode = "400", description = "Invalid request or undocumented field", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"reason is required.\"}")))
    @ApiResponse(responseCode = "404", description = "Requested catalog or account fixture does not exist", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"The requested resource is unavailable.\"}")))
    @ApiResponse(responseCode = "409", description = "Existing code or incompatible operational fixture", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_ACCOUNT_STATE\",\"message\":\"Only a PARTNER account can receive a point assignment.\"}")))

    public AdminAccountOperationView assign(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @Parameter(example = "2") @PathVariable long partnerId,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = AssignPartnerRequest.class), examples = @ExampleObject(value = """
                    {"pointCode":"PT-0002","reason":"Demo partner assignment."}
                    """))) @RequestBody AssignPartnerRequest request) {
        return operations.assignPartner(actor, partnerId, request);
    }
}
