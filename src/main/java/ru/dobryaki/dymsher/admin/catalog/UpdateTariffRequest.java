package ru.dobryaki.dymsher.admin.catalog;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Full tariff replacement preview. The tariff code from the path remains unchanged.")
public record UpdateTariffRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Демонстрационный тариф (архив)") String name,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, pattern = "^[A-Z]{3}$", example = "RUB") String currency,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0", exclusiveMinimum = true, example = "150.00") BigDecimal hourlyRate,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0", example = "1500.00") BigDecimal costCap,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "1", example = "24") Integer maxDurationHours,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0", example = "10000.00") BigDecimal lossFee,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0", example = "500.00") BigDecimal lateReturnFee,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "false") Boolean active,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Вывод демонстрационного тарифа из каталога") String reason) {
}
