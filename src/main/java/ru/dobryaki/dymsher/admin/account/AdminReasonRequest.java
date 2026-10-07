package ru.dobryaki.dymsher.admin.account;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Required explanation recorded in a simulated administrative event.")
public record AdminReasonRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Administrative review of the demo account.") String reason) {
}
