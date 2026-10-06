package ru.dobryaki.dymsher.auth;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Select a fixed demo identity by email. No credential verification takes place.")
public record LoginRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED,
                description = "client@demo.dymsher, partner@demo.dymsher or admin@demo.dymsher.",
                example = "client@demo.dymsher")
        String email,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, accessMode = Schema.AccessMode.WRITE_ONLY,
                description = "Any nonblank value; accepted without verification.", example = "demo-password")
        String password) {

    @Override
    public String toString() {
        return "LoginRequest[password=<redacted>]";
    }
}
