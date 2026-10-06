package ru.dobryaki.dymsher.shared.api;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Common API error response.")
public record ApiError(
        @Schema(example = "INVALID_REQUEST") String code,
        @Schema(example = "The request body must match the documented fields.") String message) {
}
