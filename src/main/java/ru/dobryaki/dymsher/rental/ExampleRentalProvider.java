package ru.dobryaki.dymsher.rental;


import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import ru.dobryaki.dymsher.shared.model.RentalStatus;

@Component
public class ExampleRentalProvider implements RentalProvider {
    @Override
    public List<RentalRecord> listForClient(long clientId) {
        return RentalFixtures.CATALOG.stream().filter(rental -> rental.clientId() == clientId).toList();
    }

    @Override
    public Optional<RentalRecord> findForClient(long rentalId, long clientId) {
        return listForClient(clientId).stream().filter(rental -> rental.id() == rentalId).findFirst();
    }

    @Override
    public Optional<RentalRecord> bookingAtPoint(String pointCode) {
        return List.of(RentalFixtures.BOOKED, RentalFixtures.SECOND_POINT_BOOKED).stream()
                .filter(rental -> rental.issuePointCode().equals(pointCode)).findFirst();
    }

    @Override
    public List<RentalRecord> bookingsAtPoint(String pointCode) {
        return RentalFixtures.CATALOG.stream().filter(rental -> rental.status() == RentalStatus.BOOKED)
                .filter(rental -> rental.issuePointCode().equals(pointCode)).toList();
    }

    @Override
    public Optional<RentalRecord> bookingForIssue(String bookingCode, String pointCode) {
        return bookingsAtPoint(pointCode).stream().filter(rental -> rental.bookingCode().equals(bookingCode)).findFirst();
    }

    @Override
    public Optional<RentalRecord> activeForReturn(String kitCode) {
        return RentalFixtures.CATALOG.stream().filter(rental -> rental.kitCode().equals(kitCode))
                .filter(rental -> rental.status() == RentalStatus.BOOKED || rental.status() == RentalStatus.ACTIVE
                        || rental.status() == RentalStatus.OVERDUE)
                .map(rental -> rental.status() == RentalStatus.BOOKED ? RentalFixtures.issued(rental) : rental).findFirst();
    }

    @Override
    public RentalRecord cancelledExample(RentalRecord booked) { return RentalFixtures.cancelled(booked); }
    @Override
    public RentalRecord issuedExample(RentalRecord booked) { return RentalFixtures.issued(booked); }
    @Override
    public RentalRecord returnedExample(RentalRecord issued, String pointCode, PricingQuote quote) {
        return RentalFixtures.returned(issued, pointCode, quote);
    }
}
