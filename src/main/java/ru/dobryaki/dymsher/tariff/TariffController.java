package ru.dobryaki.dymsher.tariff;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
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
    public List<TariffView> list() {
        return tariffs.list();
    }
}
