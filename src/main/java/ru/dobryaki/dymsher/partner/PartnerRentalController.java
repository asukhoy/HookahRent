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
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiError;
import ru.dobryaki.dymsher.shared.api.RentalExamples;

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
    @ApiResponse(responseCode = "200", description = "Restricted bookings at the partner point", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = PartnerRentalView.class)), examples = @ExampleObject(value = RentalExamples.PARTNER_BOOKINGS)))
    @ApiResponse(responseCode = "401", description = "Missing or invalid demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.UNAUTHORIZED)))
    @ApiResponse(responseCode = "403", description = "Wrong demo role", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.FORBIDDEN)))

    public List<PartnerRentalView> bookings(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor) { return rentals.bookings(actor); }

    @PostMapping("/issue")
    @Operation(summary = "Simulate kit issue by pickup code", description = "Use demo-partner and code 123456 for rental 1001. Returns ACTIVE / IN_RENT fixtures with no storage, code consumption or expiry checks.")
    @ApiResponse(responseCode = "200", description = "Issued rental and kit snapshots", content = @Content(mediaType = "application/json", schema = @Schema(implementation = PartnerOperationView.class), examples = @ExampleObject(value = RentalExamples.ISSUED)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.INVALID_REQUEST)))
    @ApiResponse(responseCode = "401", description = "Missing or invalid demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.UNAUTHORIZED)))
    @ApiResponse(responseCode = "403", description = "Wrong demo role", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.FORBIDDEN)))
    @ApiResponse(responseCode = "404", description = "Missing or out-of-scope resource", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.NOT_FOUND)))

    public PartnerOperationView issue(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = IssueRequest.class), examples = @ExampleObject(value = RentalExamples.ISSUE_REQUEST))) @RequestBody IssueRequest request) {
        return rentals.issue(actor, request);
    }

    @PostMapping("/return")
    @Operation(summary = "Simulate network kit return", description = "Selects a prepared issued or overdue fixture by kit code, independently of earlier calls. Use demo-partner-b and KIT-1181 for the main cross-point return. Return point comes from the actor; canned pricing stays internal.")
    @ApiResponse(responseCode = "200", description = "Completed rental and kit awaiting sanitation", content = @Content(mediaType = "application/json", schema = @Schema(implementation = PartnerOperationView.class), examples = @ExampleObject(value = RentalExamples.RETURNED)))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.INVALID_REQUEST)))
    @ApiResponse(responseCode = "401", description = "Missing or invalid demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.UNAUTHORIZED)))
    @ApiResponse(responseCode = "403", description = "Wrong demo role", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.FORBIDDEN)))
    @ApiResponse(responseCode = "404", description = "Missing or out-of-scope resource", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.NOT_FOUND)))

    public PartnerOperationView acceptReturn(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = ReturnRequest.class), examples = @ExampleObject(value = RentalExamples.RETURN_REQUEST))) @RequestBody ReturnRequest request) {
        return rentals.acceptReturn(actor, request);
    }
}
