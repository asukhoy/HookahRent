package ru.dobryaki.dymsher.rental;


import java.util.List;
import org.springframework.stereotype.Service;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.DraftAccess;
import ru.dobryaki.dymsher.shared.model.Role;

@Service
public class RentalService {
    private final RentalProvider rentals;
    public RentalService(RentalProvider rentals) { this.rentals = rentals; }

    public List<RentalView> list(ActorContext actor) {
        DraftAccess.requireRole(actor, Role.CLIENT);
        return rentals.listForClient(actor.id()).stream().map(RentalView::from).toList();
    }

    public RentalView detail(ActorContext actor, long rentalId) {
        DraftAccess.requireRole(actor, Role.CLIENT);
        return RentalView.from(rentals.findForClient(rentalId, actor.id()).orElseThrow(DraftAccess::notFound));
    }
}
