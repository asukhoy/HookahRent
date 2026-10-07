package ru.dobryaki.dymsher.kit;


import io.swagger.v3.oas.annotations.media.Schema;
import ru.dobryaki.dymsher.shared.model.KitStatus;

@Schema(description = "Kit snapshot; pointCode is null for an issued or lost kit.")
public record KitView(@Schema(example = "KIT-1181") String code,
        @Schema(nullable = true, example = "PT-0002") String pointCode, KitStatus status) {
}
