package ru.dobryaki.dymsher.kit;


import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import ru.dobryaki.dymsher.shared.model.SanitationResult;

@Schema(description = "Simulated sanitation record. It is returned without storage or audit writes.")
public record SanitationView(@Schema(example = "5001") long id, KitView kit,
        SanitationResult result, @Schema(example = "2026-01-15T12:30:00Z") Instant performedAt,
        @Schema(nullable = true) String comment) {
}
