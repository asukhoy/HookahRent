package ru.dobryaki.dymsher.tariff;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tariffs")
@Tag(name = "Public catalog", description = "Points and tariffs available without signing in")
public class TariffController {

    private final TariffService tariffs;

    public TariffController(TariffService tariffs) {
        this.tariffs = tariffs;
    }

    @GetMapping
    @Operation(summary = "List public tariffs",
            description = "Returns tariff parameters using example values in the current implementation.")
    @ApiResponse(responseCode = "200", description = "Fixed public catalog", content = @Content(mediaType = "application/json",
            array = @ArraySchema(schema = @Schema(implementation = TariffView.class)), examples = @ExampleObject(value = """
                    [
                      {"code":"TF-DEMO","name":"Демонстрационный тариф","currency":"RUB","hourlyRate":150.0,"costCap":1500.0,"maxDurationHours":24,"lossFee":10000.0,"lateReturnFee":500.0}
                    ]
                    """)))
    public List<TariffView> list() {
        return tariffs.list();
    }
}
