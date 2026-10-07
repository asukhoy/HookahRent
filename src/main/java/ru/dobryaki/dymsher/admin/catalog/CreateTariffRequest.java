package ru.dobryaki.dymsher.admin.catalog;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Simulated tariff creation. Server sets active=true.")
public record CreateTariffRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, pattern = "^TF-[A-Z0-9]+(-[A-Z0-9]+)*$", example = "TF-NEW") String code,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Новый демонстрационный тариф") String name,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, pattern = "^[A-Z]{3}$", example = "RUB") String currency,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0", exclusiveMinimum = true, example = "200.00") BigDecimal hourlyRate,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0", example = "2000.00") BigDecimal costCap,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "1", example = "24") Integer maxDurationHours,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0", example = "10000.00") BigDecimal lossFee,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0", example = "500.00") BigDecimal lateReturnFee,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Добавление демонстрационного тарифа") String reason) {
}
