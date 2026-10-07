package ru.dobryaki.dymsher.rental;


import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import ru.dobryaki.dymsher.shared.model.RentalStatus;

@Schema(description = "Client's own rental. Booking and rental share the same numeric id.")
public record RentalView(
        @Schema(example = "1001") long id,
        RentalStatus status,
        @Schema(description = "Demo pickup code, exposed only to the owning client", example = "123456") String bookingCode,
        @Schema(example = "KIT-1181") String kitCode,
        @Schema(example = "PT-0001") String issuePointCode,
        @Schema(example = "PT-0002", nullable = true) String returnPointCode,
        @Schema(example = "TF-DEMO") String tariffCode,
        @Schema(example = "2026-01-15T10:00:00Z") Instant bookedAt,
        @Schema(example = "2026-01-15T10:15:00Z") Instant bookingExpiresAt,
        @Schema(nullable = true, example = "2026-01-15T10:05:00Z") Instant startedAt,
        @Schema(nullable = true, example = "2026-01-15T12:05:00Z") Instant endedAt,
        @Schema(description = "Canned charge, not a calculated amount", nullable = true, example = "300.00") BigDecimal cost,
        @Schema(nullable = true, example = "0.00") BigDecimal penalty,
        @Schema(example = "RUB") String currency) {
    public static RentalView from(RentalRecord rental) {
        return new RentalView(rental.id(), rental.status(), rental.bookingCode(), rental.kitCode(),
                rental.issuePointCode(), rental.returnPointCode(), rental.tariffCode(), rental.bookedAt(),
                rental.bookingExpiresAt(), rental.startedAt(), rental.endedAt(), rental.cost(),
                rental.penalty(), rental.currency());
    }
}
