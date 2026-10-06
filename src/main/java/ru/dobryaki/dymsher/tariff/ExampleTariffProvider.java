package ru.dobryaki.dymsher.tariff;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Component;

/** Фиксированные параметры для API-примеров, не коммерческое предложение. */
@Component
public class ExampleTariffProvider implements TariffProvider {

    private static final List<TariffView> TARIFFS = List.of(new TariffView(
            "TF-DEMO", "Демонстрационный тариф", "RUB",
            new BigDecimal("150.00"), new BigDecimal("1500.00"), 24,
            new BigDecimal("10000.00"), new BigDecimal("500.00")));

    @Override
    public List<TariffView> list() {
        return TARIFFS;
    }
}
