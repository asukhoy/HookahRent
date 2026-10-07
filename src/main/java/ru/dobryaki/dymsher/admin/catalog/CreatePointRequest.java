package ru.dobryaki.dymsher.admin.catalog;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Simulated point creation. New point is active with zero ready kits.")
public record CreatePointRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, pattern = "^PT-[0-9]{4}$", example = "PT-0003") String code,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Демо-точка В (кафе)") String name,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "ул. Примерная, 3") String address,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Открытие демонстрационной точки") String reason) {
}
