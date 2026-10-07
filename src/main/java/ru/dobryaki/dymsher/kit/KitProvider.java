package ru.dobryaki.dymsher.kit;


import java.util.List;
import java.util.Optional;

/** Point-scoped catalog and pre-prepared sanitation-stage fixtures. */
public interface KitProvider {
    List<KitView> listAtPoint(String pointCode);
    Optional<KitView> sanitationCandidate(String kitCode, String pointCode);
}
