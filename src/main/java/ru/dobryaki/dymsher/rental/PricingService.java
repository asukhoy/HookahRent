package ru.dobryaki.dymsher.rental;


import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import ru.dobryaki.dymsher.shared.model.RentalStatus;

/** Pricing extension point for the real implementation. Values are canned, never calculated. */
@Service
public class PricingService {
    public PricingQuote quoteForReturn(RentalRecord rental) {
        return new PricingQuote(rental.tariffCode(), new BigDecimal("300.00"),
                rental.status() == RentalStatus.OVERDUE ? new BigDecimal("500.00") : new BigDecimal("0.00"), "RUB");
    }
}
