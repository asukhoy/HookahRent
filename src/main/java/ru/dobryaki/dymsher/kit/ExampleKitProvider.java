package ru.dobryaki.dymsher.kit;


import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import ru.dobryaki.dymsher.shared.model.KitStatus;

@Component
public class ExampleKitProvider implements KitProvider {
    @Override
    public List<KitView> listAtPoint(String pointCode) {
        return KitFixtures.CATALOG.stream().filter(kit -> kit.pointCode().equals(pointCode)).toList();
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
