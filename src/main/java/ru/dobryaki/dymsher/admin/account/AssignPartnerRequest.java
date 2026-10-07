package ru.dobryaki.dymsher.admin.account;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Preview assigning an existing partner to an existing point.")
public record AssignPartnerRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "PT-0002") String pointCode,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Prepare a partner assignment to point B.") String reason) {
}
