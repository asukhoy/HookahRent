package ru.dobryaki.dymsher.point;

import java.util.List;

/** Источник публичного каталога: статические примеры или база данных. */
public interface PointProvider {

    List<PointView> list();
}
