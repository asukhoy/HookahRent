package ru.dobryaki.dymsher.admin.catalog;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Simulated kit creation at an existing point. Server sets NEEDS_SANITATION.")
public record CreateKitRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, pattern = "^KIT-[0-9]{4}$", example = "KIT-3001") String code,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, pattern = "^PT-[0-9]{4}$", example = "PT-0002") String pointCode,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Прием нового комплекта") String reason) {
}
