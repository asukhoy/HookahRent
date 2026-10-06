package ru.dobryaki.dymsher.tariff;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/** Публичные параметры тарифа. */
@Schema(description = "Public tariff parameters")
public record TariffView(
        @Schema(example = "TF-DEMO") String code,
        @Schema(example = "Демонстрационный тариф") String name,
        @Schema(example = "RUB") String currency,
        @Schema(description = "Hourly charge", example = "150.00") BigDecimal hourlyRate,
        @Schema(description = "Rental charge cap before fees", example = "1500.00") BigDecimal costCap,
        @Schema(description = "Maximum rental duration in hours", example = "24") int maxDurationHours,
        @Schema(description = "Loss fee", example = "10000.00") BigDecimal lossFee,
        @Schema(description = "Late return fee", example = "500.00") BigDecimal lateReturnFee) {
}
