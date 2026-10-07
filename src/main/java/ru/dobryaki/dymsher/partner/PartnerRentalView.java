package ru.dobryaki.dymsher.partner;


import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import ru.dobryaki.dymsher.rental.RentalRecord;
import ru.dobryaki.dymsher.shared.model.RentalStatus;

@Schema(description = "Restricted partner view: no client identity, contacts, booking code or debt.")
public record PartnerRentalView(
        @Schema(example = "1001") long id, RentalStatus status,
        @Schema(example = "KIT-1181") String kitCode,
        @Schema(example = "PT-0001") String issuePointCode,
        @Schema(nullable = true, example = "PT-0002") String returnPointCode,
        Instant bookedAt, Instant bookingExpiresAt,
        @Schema(nullable = true) Instant startedAt,
        @Schema(nullable = true) Instant endedAt) {
    public static PartnerRentalView from(RentalRecord rental) {
        return new PartnerRentalView(rental.id(), rental.status(), rental.kitCode(), rental.issuePointCode(),
                rental.returnPointCode(), rental.bookedAt(), rental.bookingExpiresAt(),
                rental.startedAt(), rental.endedAt());
    }
}
