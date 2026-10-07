package ru.dobryaki.dymsher.kit;


import io.swagger.v3.oas.annotations.media.Schema;
import ru.dobryaki.dymsher.shared.model.SanitationResult;

public record SanitationRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "CLEANED") SanitationResult result,
        @Schema(description = "Required for DAMAGED", nullable = true, example = "Обработка выполнена, комплектность проверена.") String comment) {
}
