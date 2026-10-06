package ru.dobryaki.dymsher.point;

import io.swagger.v3.oas.annotations.media.Schema;

/** Точка выдачи в публичном ответе: только то, что нужно для выбора точки, без внутренних идентификаторов. */
@Schema(description = "Public pickup point with its address and number of ready kits")
public record PointView(
        @Schema(example = "PT-0001") String code,
        @Schema(example = "Демо-точка А (кальянная)") String name,
        @Schema(example = "ул. Учебная, 1") String address,
        @Schema(description = "Number of kits ready for issue", example = "2") long readyKits) {
}
