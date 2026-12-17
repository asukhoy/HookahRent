package ru.dobryaki.dymsher.admin.catalog;

import io.swagger.v3.oas.annotations.media.Schema;

public record UpdatePointRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Демо-точка А (ремонт)") String name,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "ул. Учебная, 1") String address,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "false") Boolean active,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Плановое закрытие на ремонт") String reason) {
}
