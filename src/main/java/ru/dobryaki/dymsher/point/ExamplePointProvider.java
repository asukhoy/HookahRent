package ru.dobryaki.dymsher.point;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Фиксированные примеры; бронирование не изменяет их количество. */
@Component
@Profile("!db")
public class ExamplePointProvider implements PointProvider {

    private static final List<PointView> POINTS = List.of(
            new PointView("PT-0001", "Демо-точка А (кальянная)", "ул. Учебная, 1", 2),
            new PointView("PT-0002", "Демо-точка Б (хостел)", "пр. Демонстрационный, 15", 1));

    @Override
    public List<PointView> list() {
        return POINTS;
    }
}
