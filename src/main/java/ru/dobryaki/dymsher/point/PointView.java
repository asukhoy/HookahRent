package ru.dobryaki.dymsher.point;

/** Точка выдачи в публичном ответе: только то, что нужно для выбора точки, без внутренних идентификаторов. */
public record PointView(String code, String name, String address, long readyKits) {
}
