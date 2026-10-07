package ru.dobryaki.dymsher.admin.account;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Preview creation of a partner assigned to an existing point. Role is always PARTNER; no password or token is created.")
public record CreatePartnerRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "partner-c@demo.dymsher") String email,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "+70000000005") String phone,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "PT-0001") String partnerPointCode,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Prepare an additional partner for point A.") String reason) {
}
