package ru.dobryaki.dymsher.rental;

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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiError;

import java.util.List;

@RestController
@RequestMapping("/api/rentals")
@Tag(name = "Client rentals", description = "Owned fixed catalog of independent scenario fixtures.")
@SecurityRequirement(name = "exampleBearer")
public class RentalController {
    private final RentalService rentals;
    public RentalController(RentalService rentals) { this.rentals = rentals; }

    @GetMapping
    @Operation(summary = "List owned demo rentals", description = "Fixed examples, including BOOKED, ACTIVE, COMPLETED, OVERDUE and CANCELLED. They are independent scenarios, not concurrent account state.")
    @ApiResponse(responseCode = "200", description = "Owned example rentals", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = RentalView.class)), examples = @ExampleObject(value = """
                    [
                      {"id":1001,"status":"BOOKED","bookingCode":"123456","kitCode":"KIT-1181","issuePointCode":"PT-0001","returnPointCode":null,"tariffCode":"TF-DEMO","bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":null,"endedAt":null,"cost":null,"penalty":null,"currency":"RUB"},
                      {"id":1101,"status":"BOOKED","bookingCode":"654321","kitCode":"KIT-2181","issuePointCode":"PT-0002","returnPointCode":null,"tariffCode":"TF-DEMO","bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":null,"endedAt":null,"cost":null,"penalty":null,"currency":"RUB"},
                      {"id":1002,"status":"ACTIVE","bookingCode":"234567","kitCode":"KIT-2182","issuePointCode":"PT-0002","returnPointCode":null,"tariffCode":"TF-DEMO","bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":"2026-01-15T10:05:00Z","endedAt":null,"cost":null,"penalty":null,"currency":"RUB"},
                      {"id":1003,"status":"COMPLETED","bookingCode":"345678","kitCode":"KIT-1191","issuePointCode":"PT-0001","returnPointCode":"PT-0001","tariffCode":"TF-DEMO","bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":"2026-01-15T10:05:00Z","endedAt":"2026-01-15T12:05:00Z","cost":300.0,"penalty":0.0,"currency":"RUB"},
                      {"id":1004,"status":"OVERDUE","bookingCode":"456789","kitCode":"KIT-2192","issuePointCode":"PT-0002","returnPointCode":null,"tariffCode":"TF-DEMO","bookedAt":"2026-01-14T08:55:00Z","bookingExpiresAt":"2026-01-14T09:10:00Z","startedAt":"2026-01-14T09:00:00Z","endedAt":null,"cost":null,"penalty":10000.0,"currency":"RUB"},
                      {"id":1005,"status":"CANCELLED","bookingCode":"567890","kitCode":"KIT-1184","issuePointCode":"PT-0001","returnPointCode":null,"tariffCode":"TF-DEMO","bookedAt":"2026-01-15T10:00:00Z","bookingExpiresAt":"2026-01-15T10:15:00Z","startedAt":null,"endedAt":null,"cost":null,"penalty":null,"currency":"RUB"}
                    ]
                    """)))
    @ApiResponse(responseCode = "401", description = "Missing or invalid demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    @ApiResponse(responseCode = "403", description = "Wrong demo role", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))

    public List<RentalView> list(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor) { return rentals.list(actor); }

    @GetMapping("/{rentalId}")
    @Operation(summary = "Get an owned demo rental", description = "Fixture 1001 always reads BOOKED; action responses do not change the catalog. Unknown and foreign ids share the same 404 response.")
    @ApiResponse(responseCode = "200", description = "Owned example rental", content = @Content(mediaType = "application/json", schema = @Schema(implementation = RentalView.class), examples = {
                @ExampleObject(name = "booked", value = """
                        {
                          "id": 1001,
                          "status": "BOOKED",
                          "bookingCode": "123456",
                          "kitCode": "KIT-1181",
                          "issuePointCode": "PT-0001",
                          "returnPointCode": null,
                          "tariffCode": "TF-DEMO",
                          "bookedAt": "2026-01-15T10:00:00Z",
                          "bookingExpiresAt": "2026-01-15T10:15:00Z",
                          "startedAt": null,
                          "endedAt": null,
                          "cost": null,
                          "penalty": null,
                          "currency": "RUB"
                        }
                        """),
                @ExampleObject(name = "active", value = """
                        {
                          "id": 1002,
                          "status": "ACTIVE",
                          "bookingCode": "234567",
                          "kitCode": "KIT-2182",
                          "issuePointCode": "PT-0002",
                          "returnPointCode": null,
                          "tariffCode": "TF-DEMO",
                          "bookedAt": "2026-01-15T10:00:00Z",
                          "bookingExpiresAt": "2026-01-15T10:15:00Z",
                          "startedAt": "2026-01-15T10:05:00Z",
                          "endedAt": null,
                          "cost": null,
                          "penalty": null,
                          "currency": "RUB"
                        }
                        """),
                @ExampleObject(name = "completed", value = """
                        {
                          "id": 1003,
                          "status": "COMPLETED",
                          "bookingCode": "345678",
                          "kitCode": "KIT-1191",
                          "issuePointCode": "PT-0001",
                          "returnPointCode": "PT-0001",
                          "tariffCode": "TF-DEMO",
                          "bookedAt": "2026-01-15T10:00:00Z",
                          "bookingExpiresAt": "2026-01-15T10:15:00Z",
                          "startedAt": "2026-01-15T10:05:00Z",
                          "endedAt": "2026-01-15T12:05:00Z",
                          "cost": 300.0,
                          "penalty": 0.0,
                          "currency": "RUB"
                        }
                        """),
                @ExampleObject(name = "overdue", value = """
                        {
                          "id": 1004,
                          "status": "OVERDUE",
                          "bookingCode": "456789",
                          "kitCode": "KIT-2192",
                          "issuePointCode": "PT-0002",
                          "returnPointCode": null,
                          "tariffCode": "TF-DEMO",
                          "bookedAt": "2026-01-14T08:55:00Z",
                          "bookingExpiresAt": "2026-01-14T09:10:00Z",
                          "startedAt": "2026-01-14T09:00:00Z",
                          "endedAt": null,
                          "cost": null,
                          "penalty": 10000.0,
                          "currency": "RUB"
                        }
                        """),
                @ExampleObject(name = "cancelled", value = """
                        {
                          "id": 1005,
                          "status": "CANCELLED",
                          "bookingCode": "567890",
                          "kitCode": "KIT-1184",
                          "issuePointCode": "PT-0001",
                          "returnPointCode": null,
                          "tariffCode": "TF-DEMO",
                          "bookedAt": "2026-01-15T10:00:00Z",
                          "bookingExpiresAt": "2026-01-15T10:15:00Z",
                          "startedAt": null,
                          "endedAt": null,
                          "cost": null,
                          "penalty": null,
                          "currency": "RUB"
                        }
                        """)
            }))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"Use the documented parameter format.\"}")))
    @ApiResponse(responseCode = "401", description = "Missing or invalid demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    @ApiResponse(responseCode = "403", description = "Wrong demo role", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))
    @ApiResponse(responseCode = "404", description = "Missing or out-of-scope resource", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"The requested resource is unavailable.\"}")))

    public RentalView detail(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @Parameter(example = "1001") @PathVariable long rentalId) {
        return rentals.detail(actor, rentalId);
    }
}
