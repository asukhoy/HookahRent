package ru.dobryaki.dymsher.rental;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import ru.dobryaki.dymsher.shared.model.RentalStatus;

@Component
public class ExampleRentalProvider implements RentalProvider {
    private static final Instant BOOKED_AT = Instant.parse("2026-01-15T10:00:00Z");
    private static final Instant EXPIRES_AT = Instant.parse("2026-01-15T10:15:00Z");
    private static final Instant STARTED_AT = Instant.parse("2026-01-15T10:05:00Z");
    private static final Instant RETURNED_AT = Instant.parse("2026-01-15T12:05:00Z");
    private static final RentalRecord BOOKED = record(1001, 1, RentalStatus.BOOKED, "123456", "KIT-1181", "PT-0001");
    private static final RentalRecord SECOND_POINT_BOOKED = record(1101, 1, RentalStatus.BOOKED, "654321", "KIT-2181", "PT-0002");
    private static final List<RentalRecord> RENTALS = List.of(BOOKED, SECOND_POINT_BOOKED,
            record(1002, 1, RentalStatus.ACTIVE, "234567", "KIT-2182", "PT-0002"),
            record(1003, 1, RentalStatus.COMPLETED, "345678", "KIT-1191", "PT-0001"),
            record(1004, 1, RentalStatus.OVERDUE, "456789", "KIT-2192", "PT-0002"),
            record(1005, 1, RentalStatus.CANCELLED, "567890", "KIT-1184", "PT-0001"),
            record(1006, 9, RentalStatus.BOOKED, "987654", "KIT-9999", "PT-0002"));

    @Override
    public List<RentalRecord> list() {
        return RENTALS;
    }

    @Override
    public List<RentalRecord> listForClient(long clientId) {
        return RENTALS.stream().filter(rental -> rental.clientId() == clientId).toList();
    }

    @Override
    public Optional<RentalRecord> findForClient(long rentalId, long clientId) {
        return listForClient(clientId).stream().filter(rental -> rental.id() == rentalId).findFirst();
    }

    @Override
    public Optional<RentalRecord> bookingAtPoint(String pointCode) {
        return List.of(BOOKED, SECOND_POINT_BOOKED).stream()
                .filter(rental -> rental.issuePointCode().equals(pointCode)).findFirst();
    }

    @Override
    public List<RentalRecord> bookingsAtPoint(String pointCode) {
        return RENTALS.stream().filter(rental -> rental.status() == RentalStatus.BOOKED)
                .filter(rental -> rental.issuePointCode().equals(pointCode)).toList();
    }

    @Override
    public Optional<RentalRecord> bookingForIssue(String bookingCode, String pointCode) {
        return bookingsAtPoint(pointCode).stream().filter(rental -> rental.bookingCode().equals(bookingCode)).findFirst();
    }

    @Override
    public Optional<RentalRecord> activeForReturn(String kitCode) {
        return RENTALS.stream().filter(rental -> rental.kitCode().equals(kitCode))
                .filter(rental -> rental.status() == RentalStatus.BOOKED || rental.status() == RentalStatus.ACTIVE
                        || rental.status() == RentalStatus.OVERDUE)
                .map(rental -> rental.status() == RentalStatus.BOOKED ? issued(rental) : rental).findFirst();
    }

    @Override
    public RentalRecord cancelledExample(RentalRecord booked) { return cancelled(booked); }
    @Override
    public RentalRecord issuedExample(RentalRecord booked) { return issued(booked); }
    @Override
    public RentalRecord returnedExample(RentalRecord issued, String pointCode, PricingQuote quote) {
        return returned(issued, pointCode, quote);
    }

    private static RentalRecord cancelled(RentalRecord booked) {
        return new RentalRecord(booked.id(), booked.clientId(), RentalStatus.CANCELLED, booked.bookingCode(),
                booked.kitCode(), booked.issuePointCode(), null, booked.tariffCode(), booked.bookedAt(),
                booked.bookingExpiresAt(), null, null, null, null, booked.currency());
    }

    private static RentalRecord issued(RentalRecord booked) {
        return new RentalRecord(booked.id(), booked.clientId(), RentalStatus.ACTIVE, booked.bookingCode(),
                booked.kitCode(), booked.issuePointCode(), null, booked.tariffCode(), booked.bookedAt(),
                booked.bookingExpiresAt(), STARTED_AT, null, null, null, booked.currency());
    }

    private static RentalRecord returned(RentalRecord issued, String pointCode, PricingQuote quote) {
        return new RentalRecord(issued.id(), issued.clientId(), RentalStatus.COMPLETED, issued.bookingCode(),
                issued.kitCode(), issued.issuePointCode(), pointCode, issued.tariffCode(), issued.bookedAt(),
                issued.bookingExpiresAt(), issued.startedAt(), RETURNED_AT, quote.cost(), quote.penalty(), quote.currency());
    }

    private static RentalRecord record(long id, long clientId, RentalStatus status, String code, String kit, String point) {
        Instant start = switch (status) {
            case ACTIVE, COMPLETED -> STARTED_AT;
            case OVERDUE -> Instant.parse("2026-01-14T09:00:00Z");
            default -> null;
        };
        Instant booked = status == RentalStatus.OVERDUE ? Instant.parse("2026-01-14T08:55:00Z") : BOOKED_AT;
        Instant expires = status == RentalStatus.OVERDUE ? Instant.parse("2026-01-14T09:10:00Z") : EXPIRES_AT;
        return new RentalRecord(id, clientId, status, code, kit, point,
                status == RentalStatus.COMPLETED ? "PT-0001" : null, "TF-DEMO", booked, expires,
                start, status == RentalStatus.COMPLETED ? RETURNED_AT : null,
                status == RentalStatus.COMPLETED ? new BigDecimal("300.00") : null,
                status == RentalStatus.OVERDUE ? new BigDecimal("10000.00")
                        : status == RentalStatus.COMPLETED ? new BigDecimal("0.00") : null, "RUB");
    }
}
