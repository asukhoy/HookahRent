package ru.dobryaki.dymsher.auth;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Registration input. Required fields are checked; the response is a fixed example account.")
public record RegisterRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "client@demo.dymsher") String email,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "+70000000001") String phone,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, accessMode = Schema.AccessMode.WRITE_ONLY,
                description = "Any nonblank demo value. It is neither verified nor stored.", example = "demo-password")
        String password,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Must be true.", example = "true")
        Boolean adultConfirmed) {

    @Override
    public String toString() {
        return "RegisterRequest[password=<redacted>]";
    }
}
