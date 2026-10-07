package ru.dobryaki.dymsher.kit;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import ru.dobryaki.dymsher.shared.model.KitStatus;

@Component
public class ExampleKitProvider implements KitProvider {
    private static final List<KitView> KITS = List.of(
            new KitView("KIT-1181", "PT-0001", KitStatus.RESERVED),
            new KitView("KIT-1182", "PT-0001", KitStatus.READY),
            new KitView("KIT-1183", "PT-0001", KitStatus.READY),
            new KitView("KIT-1191", "PT-0001", KitStatus.NEEDS_SANITATION),
            new KitView("KIT-1192", "PT-0001", KitStatus.REPAIR),
            new KitView("KIT-2181", "PT-0002", KitStatus.RESERVED),
            new KitView("KIT-2183", "PT-0002", KitStatus.READY),
            new KitView("KIT-9999", "PT-0002", KitStatus.RESERVED));

    @Override
    public List<KitView> listAtPoint(String pointCode) {
        return KITS.stream().filter(kit -> kit.pointCode().equals(pointCode)).toList();
    }

    @Override
    public Optional<KitView> sanitationCandidate(String kitCode, String pointCode) {
        // Main lifecycle's prepared return-stage fixture: KIT-1181 has been returned at point B.
        // The list endpoint independently shows the initial catalog; no action changes that list.
        if (kitCode.equals("KIT-1181") && pointCode.equals("PT-0002")) {
            return Optional.of(new KitView(kitCode, pointCode, KitStatus.NEEDS_SANITATION));
        }
        return listAtPoint(pointCode).stream().filter(kit -> kit.code().equals(kitCode)).findFirst();
    }
}
