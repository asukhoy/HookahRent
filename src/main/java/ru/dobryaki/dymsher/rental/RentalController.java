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
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiError;
import ru.dobryaki.dymsher.shared.api.RentalExamples;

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
    @ApiResponse(responseCode = "200", description = "Owned example rentals", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = RentalView.class)), examples = @ExampleObject(value = RentalExamples.RENTAL_LIST)))
    @ApiResponse(responseCode = "401", description = "Missing or invalid demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.UNAUTHORIZED)))
    @ApiResponse(responseCode = "403", description = "Wrong demo role", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.FORBIDDEN)))

    public List<RentalView> list(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor) { return rentals.list(actor); }

    @GetMapping("/{rentalId}")
    @Operation(summary = "Get an owned demo rental", description = "Fixture 1001 always reads BOOKED; action responses do not change the catalog. Unknown and foreign ids share the same 404 response.")
    @ApiResponse(responseCode = "200", description = "Owned example rental", content = @Content(mediaType = "application/json", schema = @Schema(implementation = RentalView.class), examples = {
            @ExampleObject(name = "booked", value = RentalExamples.BOOKED),
            @ExampleObject(name = "activeStage", value = RentalExamples.ACTIVE),
            @ExampleObject(name = "completedStage", value = RentalExamples.COMPLETED),
            @ExampleObject(name = "cancelledStage", value = RentalExamples.CANCELLED)}))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.INVALID_REQUEST)))
    @ApiResponse(responseCode = "401", description = "Missing or invalid demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.UNAUTHORIZED)))
    @ApiResponse(responseCode = "403", description = "Wrong demo role", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.FORBIDDEN)))
    @ApiResponse(responseCode = "404", description = "Missing or out-of-scope resource", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.NOT_FOUND)))

    public RentalView detail(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @Parameter(example = "1001") @PathVariable long rentalId) {
        return rentals.detail(actor, rentalId);
    }
}
