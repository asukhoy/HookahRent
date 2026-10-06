package ru.dobryaki.dymsher.auth;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Fixed demo token and account. The token is an identity selector, not a JWT.")
public record LoginResponse(
        @Schema(example = "Bearer") String tokenType,
        @Schema(description = "Fixed token: demo-client, demo-partner or demo-admin.", example = "demo-client")
        String accessToken,
        AccountView account) {
}
