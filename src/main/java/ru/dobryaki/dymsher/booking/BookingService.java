package ru.dobryaki.dymsher.booking;


import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import ru.dobryaki.dymsher.point.PointService;
import ru.dobryaki.dymsher.rental.RentalProvider;
import ru.dobryaki.dymsher.rental.RentalView;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiException;
import ru.dobryaki.dymsher.shared.api.DraftAccess;
import ru.dobryaki.dymsher.shared.model.RentalStatus;
import ru.dobryaki.dymsher.shared.model.Role;

@Service
public class BookingService {
    private final RentalProvider rentals;
    private final PointService points;

    public BookingService(RentalProvider rentals, PointService points) {
        this.rentals = rentals;
        this.points = points;
    }

    public RentalView create(ActorContext actor, CreateBookingRequest request) {
        DraftAccess.requireRole(actor, Role.CLIENT);
        DraftAccess.requireNonblank(request.pointCode(), "pointCode");
        if (points.list().stream().noneMatch(point -> point.code().equals(request.pointCode()))) {
            throw DraftAccess.notFound();
        }
        return RentalView.from(rentals.bookingAtPoint(request.pointCode())
                .filter(rental -> rental.clientId() == actor.id()).orElseThrow(DraftAccess::notFound));
    }

    public RentalView cancel(ActorContext actor, long bookingId) {
        DraftAccess.requireRole(actor, Role.CLIENT);
        var booked = rentals.findForClient(bookingId, actor.id()).orElseThrow(DraftAccess::notFound);
        if (booked.status() != RentalStatus.BOOKED) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_RENTAL_STATE", "Only a BOOKED fixture can be cancelled.");
        }
        return RentalView.from(rentals.cancelledExample(booked));
    }
}
