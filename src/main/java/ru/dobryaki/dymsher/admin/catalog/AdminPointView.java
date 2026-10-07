package ru.dobryaki.dymsher.admin.catalog;

import io.swagger.v3.oas.annotations.media.Schema;
import ru.dobryaki.dymsher.point.PointView;

/** Administrative point snapshot. Command results do not change later queries. */
@Schema(description = "Administrative point view. All values are simulated.")
public record AdminPointView(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "PT-0001") String code,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Демо-точка А (кальянная)") String name,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "ул. Учебная, 1") String address,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "true") boolean active,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "2") long readyKits) {

    public static AdminPointView from(PointView point) {
        return new AdminPointView(point.code(), point.name(), point.address(), true, point.readyKits());
    }
}
