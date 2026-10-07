package ru.dobryaki.dymsher.booking;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiError;

import ru.dobryaki.dymsher.rental.RentalView;

@RestController
@RequestMapping("/api/bookings")
@Tag(name = "Client bookings", description = "Simulated creation and cancellation; no state is stored.")
@SecurityRequirement(name = "exampleBearer")
public class BookingController {
    private final BookingService bookings;
    public BookingController(BookingService bookings) { this.bookings = bookings; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a demo booking", description = "Returns the point's fixed BOOKED snapshot. Repeated calls return the same id; no kit is reserved, no account restrictions are processed.")
    @ApiResponse(responseCode = "201", description = "Canned booking", content = @Content(mediaType = "application/json", schema = @Schema(implementation = RentalView.class), examples = @ExampleObject(value = "{\"id\":1001,\"status\":\"BOOKED\",\"bookingCode\":\"123456\",\"kitCode\":\"KIT-1181\",\"issuePointCode\":\"PT-0001\",\"returnPointCode\":null,\"tariffCode\":\"TF-DEMO\",\"bookedAt\":\"2026-01-15T10:00:00Z\",\"bookingExpiresAt\":\"2026-01-15T10:15:00Z\",\"startedAt\":null,\"endedAt\":null,\"cost\":null,\"penalty\":null,\"currency\":\"RUB\"}")))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"pointCode is required.\"}")))
    @ApiResponse(responseCode = "401", description = "Missing or invalid demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    @ApiResponse(responseCode = "403", description = "Wrong demo role", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))
    @ApiResponse(responseCode = "404", description = "Missing or out-of-scope resource", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"The requested resource is unavailable.\"}")))

    public RentalView create(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = CreateBookingRequest.class), examples = @ExampleObject(value = "{\"pointCode\":\"PT-0001\"}"))) @RequestBody CreateBookingRequest request) {
        return bookings.create(actor, request);
    }

    @PostMapping("/{bookingId}/cancel")
    @Operation(summary = "Cancel an owned demo booking", description = "Returns a CANCELLED snapshot for a BOOKED catalog fixture. GET and list responses remain unchanged.")
    @ApiResponse(responseCode = "200", description = "Canned cancelled booking", content = @Content(mediaType = "application/json", schema = @Schema(implementation = RentalView.class), examples = @ExampleObject(value = "{\"id\":1001,\"status\":\"CANCELLED\",\"bookingCode\":\"123456\",\"kitCode\":\"KIT-1181\",\"issuePointCode\":\"PT-0001\",\"returnPointCode\":null,\"tariffCode\":\"TF-DEMO\",\"bookedAt\":\"2026-01-15T10:00:00Z\",\"bookingExpiresAt\":\"2026-01-15T10:15:00Z\",\"startedAt\":null,\"endedAt\":null,\"cost\":null,\"penalty\":null,\"currency\":\"RUB\"}")))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"Use the documented parameter format.\"}")))
    @ApiResponse(responseCode = "401", description = "Missing or invalid demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    @ApiResponse(responseCode = "403", description = "Wrong demo role", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"ACCESS_DENIED\",\"message\":\"This operation is unavailable to this demo role.\"}")))
    @ApiResponse(responseCode = "404", description = "Missing or out-of-scope resource", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"The requested resource is unavailable.\"}")))
    @ApiResponse(responseCode = "409", description = "Fixture is not BOOKED", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_RENTAL_STATE\",\"message\":\"Only a BOOKED fixture can be cancelled.\"}")))

    public RentalView cancel(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @Parameter(example = "1001") @PathVariable long bookingId) {
        return bookings.cancel(actor, bookingId);
    }
}
