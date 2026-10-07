package ru.dobryaki.dymsher.rental;


import java.math.BigDecimal;
import java.time.Instant;
import ru.dobryaki.dymsher.shared.model.RentalStatus;

/** Internal fixture record. Never serialized directly into a partner response. */
public record RentalRecord(long id, long clientId, RentalStatus status, String bookingCode,
        String kitCode, String issuePointCode, String returnPointCode, String tariffCode,
        Instant bookedAt, Instant bookingExpiresAt, Instant startedAt, Instant endedAt,
        BigDecimal cost, BigDecimal penalty, String currency) {
}
