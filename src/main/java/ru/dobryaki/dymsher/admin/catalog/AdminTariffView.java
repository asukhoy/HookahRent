package ru.dobryaki.dymsher.admin.catalog;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;
import ru.dobryaki.dymsher.tariff.TariffView;

@Schema(description = "Administrative tariff snapshot. Prices are example values, not a commercial offer.")
public record AdminTariffView(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "TF-DEMO") String code,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Демонстрационный тариф") String name,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "RUB") String currency,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "150.00") BigDecimal hourlyRate,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "1500.00") BigDecimal costCap,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "24") int maxDurationHours,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "10000.00") BigDecimal lossFee,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "500.00") BigDecimal lateReturnFee,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "true") boolean active) {

    public static AdminTariffView from(TariffView tariff) {
        return new AdminTariffView(tariff.code(), tariff.name(), tariff.currency(), tariff.hourlyRate(),
                tariff.costCap(), tariff.maxDurationHours(), tariff.lossFee(), tariff.lateReturnFee(), true);
    }
}
