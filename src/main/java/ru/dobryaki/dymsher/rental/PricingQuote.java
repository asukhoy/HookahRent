package ru.dobryaki.dymsher.rental;


import java.math.BigDecimal;

/** Placeholder pricing result. No elapsed-time calculation is performed. */
public record PricingQuote(String tariffCode, BigDecimal cost, BigDecimal penalty, String currency) {
}
