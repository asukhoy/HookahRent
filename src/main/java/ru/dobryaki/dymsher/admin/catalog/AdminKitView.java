package ru.dobryaki.dymsher.admin.catalog;

import io.swagger.v3.oas.annotations.media.Schema;
import ru.dobryaki.dymsher.kit.KitView;
import ru.dobryaki.dymsher.shared.model.KitStatus;

@Schema(description = "Administrative kit snapshot, including unlocated IN_RENT and LOST kits.")
public record AdminKitView(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "KIT-1192") String code,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true, example = "PT-0001") String pointCode,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "REPAIR") KitStatus status) {

    public static AdminKitView from(KitView kit) {
        return new AdminKitView(kit.code(), kit.pointCode(), kit.status());
    }
}
