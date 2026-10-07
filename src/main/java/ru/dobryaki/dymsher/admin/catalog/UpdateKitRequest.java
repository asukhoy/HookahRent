package ru.dobryaki.dymsher.admin.catalog;

import io.swagger.v3.oas.annotations.media.Schema;
import ru.dobryaki.dymsher.shared.model.KitStatus;

@Schema(description = "Explicit simulated administrative status management. Only local READY, NEEDS_SANITATION or REPAIR kits are eligible.")
public record UpdateKitRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, allowableValues = {"READY", "NEEDS_SANITATION", "REPAIR"}, example = "READY") KitStatus status,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Обнаружено повреждение комплекта") String reason) {
}
