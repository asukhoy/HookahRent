package ru.dobryaki.dymsher.rental;


import java.time.Instant;
import java.util.List;
import ru.dobryaki.dymsher.shared.model.RentalStatus;

/** No records were changed; rentalIds and targetStatus describe an example future batch. */
public record MaintenancePreview(String operation, Instant requestedAt, List<Long> rentalIds,
        RentalStatus targetStatus, boolean executed) {
}
