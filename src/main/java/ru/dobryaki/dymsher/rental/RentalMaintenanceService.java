package ru.dobryaki.dymsher.rental;


import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import ru.dobryaki.dymsher.shared.model.RentalStatus;

/** Callable placeholders only. No scheduler, expiration checks, debt writes or overdue processing. */
@Service
public class RentalMaintenanceService {
    public MaintenancePreview expireBookings(Instant asOf) {
        return new MaintenancePreview("BOOKING_EXPIRATION", asOf, List.of(1001L), RentalStatus.CANCELLED, false);
    }
    public MaintenancePreview processOverdue(Instant asOf) {
        return new MaintenancePreview("OVERDUE_PROCESSING", asOf, List.of(1004L), RentalStatus.OVERDUE, false);
    }
}
