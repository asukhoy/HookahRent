package ru.dobryaki.dymsher.kit;


import java.time.Instant;
import java.util.List;
import ru.dobryaki.dymsher.shared.model.KitStatus;

public final class KitFixtures {
    public static final Instant SANITIZED_AT = Instant.parse("2026-01-15T12:30:00Z");
    public static final List<KitView> CATALOG = List.of(
            new KitView("KIT-1181", "PT-0001", KitStatus.RESERVED),
            new KitView("KIT-1182", "PT-0001", KitStatus.READY),
            new KitView("KIT-1183", "PT-0001", KitStatus.READY),
            new KitView("KIT-1191", "PT-0001", KitStatus.NEEDS_SANITATION),
            new KitView("KIT-1192", "PT-0001", KitStatus.REPAIR),
            new KitView("KIT-2181", "PT-0002", KitStatus.RESERVED),
            new KitView("KIT-2183", "PT-0002", KitStatus.READY),
            new KitView("KIT-9999", "PT-0002", KitStatus.RESERVED));
    private KitFixtures() { }
}
