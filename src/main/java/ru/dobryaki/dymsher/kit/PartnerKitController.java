package ru.dobryaki.dymsher.kit;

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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiError;
import ru.dobryaki.dymsher.shared.api.RentalExamples;

import java.util.List;

@RestController
@RequestMapping("/api/partner/kits")
@Tag(name = "Partner kits", description = "Assigned-point kit catalog and canned sanitation records.")
@SecurityRequirement(name = "exampleBearer")
public class PartnerKitController {
    private final KitService kits;
    private final SanitationService sanitation;
    public PartnerKitController(KitService kits, SanitationService sanitation) {
        this.kits = kits;
        this.sanitation = sanitation;
    }

    @GetMapping
    @Operation(summary = "List kits at the assigned demo point", description = "Fixed initial inventory. Issue, return and sanitation responses do not mutate it.")
    @ApiResponse(responseCode = "200", description = "Assigned-point kit snapshots", content = @Content(mediaType = "application/json", array = @ArraySchema(schema = @Schema(implementation = KitView.class)), examples = @ExampleObject(value = RentalExamples.KITS)))
    @ApiResponse(responseCode = "401", description = "Missing or invalid demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.UNAUTHORIZED)))
    @ApiResponse(responseCode = "403", description = "Wrong demo role", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.FORBIDDEN)))

    public List<KitView> list(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor) { return kits.listForPartner(actor); }

    @PostMapping("/{kitCode}/sanitation")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Simulate sanitation or damage report", description = "Main return-stage fixture: demo-partner-b processes KIT-1181 at PT-0002. Initial inventory also supports KIT-1191 at PT-0001. CLEANED returns READY; DAMAGED requires a comment and returns REPAIR. No history is written.")
    @ApiResponse(responseCode = "201", description = "Canned sanitation record", content = @Content(mediaType = "application/json", schema = @Schema(implementation = SanitationView.class), examples = {
            @ExampleObject(name = "cleaned", value = RentalExamples.CLEANED),
            @ExampleObject(name = "damaged", value = RentalExamples.DAMAGED)}))
    @ApiResponse(responseCode = "400", description = "Malformed or invalid request", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.INVALID_REQUEST)))
    @ApiResponse(responseCode = "401", description = "Missing or invalid demo token", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.UNAUTHORIZED)))
    @ApiResponse(responseCode = "403", description = "Wrong demo role", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.FORBIDDEN)))
    @ApiResponse(responseCode = "404", description = "Missing or out-of-scope resource", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.NOT_FOUND)))
    @ApiResponse(responseCode = "409", description = "Fixture is not NEEDS_SANITATION", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = RentalExamples.KIT_CONFLICT)))

    public SanitationView record(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor, @Parameter(example = "KIT-1181") @PathVariable String kitCode,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json", schema = @Schema(implementation = SanitationRequest.class), examples = { @ExampleObject(name = "cleaned", value = RentalExamples.SANITATION_REQUEST), @ExampleObject(name = "damaged", value = RentalExamples.DAMAGED_REQUEST) })) @RequestBody SanitationRequest request) {
        return sanitation.record(actor, kitCode, request);
    }
}
