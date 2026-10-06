package ru.dobryaki.dymsher.tariff;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class TariffService {

    private final TariffProvider provider;

    public TariffService(TariffProvider provider) {
        this.provider = provider;
    }

    public List<TariffView> list() {
        return provider.list();
    }
}
