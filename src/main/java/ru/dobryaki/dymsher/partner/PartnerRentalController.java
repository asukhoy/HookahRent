package ru.dobryaki.dymsher.partner;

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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiError;

import java.util.List;

@RestController
@RequestMapping("/api/partner")
@Tag(name = "Partner rentals", description = "Point-scoped bookings and independent issue/return stage fixtures. Responses omit client data and pickup codes.")
@SecurityRequirement(name = "exampleBearer")
public class PartnerRentalController {
    private final PartnerRentalService rentals;
    public PartnerRentalController(PartnerRentalService rentals) { this.rentals = rentals; }

    @GetMapping("/bookings")
    @Operation(summary = "List demo bookings at the assigned point", description = "Pickup code is supplied by the client, never included in the partner list.")
    @ApiResponse(responseCode = "200", description = "Restricted bookings at the partner point", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = PartnerRentalView.class)), examples = @ExampleObject(value = """
                    [
                      {"id":1001,"status":"BOOKED","kitCode":"KIT-1181","issuePointCode":"PT-0001","returnPointCode":null,"bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":null,"endedAt":null}
                    ]
                    """)))
    @ApiResponse(responseCode = "401", description = "Missing or invalid demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    @ApiResponse(responseCode = "403", description = "Wrong demo role", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))

    public List<PartnerRentalView> bookings(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor) { return rentals.bookings(actor); }

    @PostMapping("/issue")
    @Operation(summary = "Simulate kit issue by pickup code", description = "Use demo-partner and code 123456 for rental 1001. Returns ACTIVE / IN_RENT fixtures with no storage, code consumption or expiry checks.")
    @ApiResponse(responseCode = "200", description = "Issued rental and kit snapshots", content = @Content(mediaType = "application/json", schema = @Schema(implementation = PartnerOperationView.class), examples = @ExampleObject(value = """
                    {
                      "rental": {
                        "id": 1001,
                        "status": "ACTIVE",
                        "kitCode": "KIT-1181",
                        "issuePointCode": "PT-0001",
                        "returnPointCode": null,
                        "bookedAt": "2026-01-15T10:00:00Z",
                        "bookingExpiresAt": "2026-01-15T10:15:00Z",
                        "startedAt": "2026-01-15T10:05:00Z",
                        "endedAt": null
                      },
                      "kit": {
                        "code": "KIT-1181",
                        "pointCode": null,
                        "status": "IN_RENT"
                      }
                    }
                    """)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"bookingCode must contain six digits.\"}")))
    @ApiResponse(responseCode = "401", description = "Missing or invalid demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    @ApiResponse(responseCode = "403", description = "Wrong demo role", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))
    @ApiResponse(responseCode = "404", description = "Missing or out-of-scope resource", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"The requested resource is unavailable.\"}")))

    public PartnerOperationView issue(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = IssueRequest.class), examples = @ExampleObject(value = "{\"bookingCode\":\"123456\"}"))) @RequestBody IssueRequest request) {
        return rentals.issue(actor, request);
    }

    @PostMapping("/return")
    @Operation(summary = "Simulate network kit return", description = "Selects a prepared issued or overdue fixture by kit code, independently of earlier calls. Use demo-partner-b and KIT-1181 for the main cross-point return. Return point comes from the actor; canned pricing stays internal.")
    @ApiResponse(responseCode = "200", description = "Completed rental and kit awaiting sanitation", content = @Content(mediaType = "application/json", schema = @Schema(implementation = PartnerOperationView.class), examples = {
                @ExampleObject(name = "returned", value = """
                        {
                          "rental": {
                            "id": 1001,
                            "status": "COMPLETED",
                            "kitCode": "KIT-1181",
                            "issuePointCode": "PT-0001",
                            "returnPointCode": "PT-0002",
                            "bookedAt": "2026-01-15T10:00:00Z",
                            "bookingExpiresAt": "2026-01-15T10:15:00Z",
                            "startedAt": "2026-01-15T10:05:00Z",
                            "endedAt": "2026-01-15T12:05:00Z"
                          },
                          "kit": {
                            "code": "KIT-1181",
                            "pointCode": "PT-0002",
                            "status": "NEEDS_SANITATION"
                          }
                        }
                        """),
                @ExampleObject(name = "overdue", value = """
                        {
                          "rental": {
                            "id": 1004,
                            "status": "COMPLETED",
                            "kitCode": "KIT-2192",
                            "issuePointCode": "PT-0002",
                            "returnPointCode": "PT-0002",
                            "bookedAt": "2026-01-14T08:55:00Z",
                            "bookingExpiresAt": "2026-01-14T09:10:00Z",
                            "startedAt": "2026-01-14T09:00:00Z",
                            "endedAt": "2026-01-15T12:05:00Z"
                          },
                          "kit": {
                            "code": "KIT-2192",
                            "pointCode": "PT-0002",
                            "status": "NEEDS_SANITATION"
                          }
                        }
                        """)
            }))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"kitCode is required.\"}")))
    @ApiResponse(responseCode = "401", description = "Missing or invalid demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    @ApiResponse(responseCode = "403", description = "Wrong demo role", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))
    @ApiResponse(responseCode = "404", description = "Missing or out-of-scope resource", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"The requested resource is unavailable.\"}")))

    public PartnerOperationView acceptReturn(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = ReturnRequest.class), examples = {
                @ExampleObject(name = "returned", value = """
                        {
                          "kitCode": "KIT-1181"
                        }
                        """),
                @ExampleObject(name = "overdue", value = """
                        {
                          "kitCode": "KIT-2192"
                        }
                        """)
            })) @RequestBody ReturnRequest request) {
        return rentals.acceptReturn(actor, request);
    }
}
