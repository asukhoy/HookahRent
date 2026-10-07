package ru.dobryaki.dymsher.rental;

import java.util.List;
import java.util.Optional;

/** Feature boundary reusable by later administration; reads fixed demo data and action snapshots only. */
public interface RentalProvider {
    List<RentalRecord> list();
    List<RentalRecord> listForClient(long clientId);
    Optional<RentalRecord> findForClient(long rentalId, long clientId);
    Optional<RentalRecord> bookingAtPoint(String pointCode);
    List<RentalRecord> bookingsAtPoint(String pointCode);
    Optional<RentalRecord> bookingForIssue(String bookingCode, String pointCode);
    Optional<RentalRecord> activeForReturn(String kitCode);
    RentalRecord cancelledExample(RentalRecord booked);
    RentalRecord issuedExample(RentalRecord booked);
    RentalRecord returnedExample(RentalRecord issued, String returnPointCode, PricingQuote quote);
}
