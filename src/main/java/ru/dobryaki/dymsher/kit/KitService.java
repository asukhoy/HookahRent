package ru.dobryaki.dymsher.kit;


import java.util.List;
import org.springframework.stereotype.Service;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.DraftAccess;

@Service
public class KitService {
    private final KitProvider kits;
    public KitService(KitProvider kits) { this.kits = kits; }
    public List<KitView> listForPartner(ActorContext actor) {
        return kits.listAtPoint(DraftAccess.partnerPoint(actor));
    }
}
