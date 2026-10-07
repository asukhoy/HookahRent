package ru.dobryaki.dymsher.partner;


import java.util.List;
import org.springframework.stereotype.Service;
import ru.dobryaki.dymsher.kit.KitView;
import ru.dobryaki.dymsher.rental.PricingService;
import ru.dobryaki.dymsher.rental.RentalProvider;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiException;
import ru.dobryaki.dymsher.shared.api.DraftAccess;
import ru.dobryaki.dymsher.shared.model.KitStatus;
import org.springframework.http.HttpStatus;

@Service
public class PartnerRentalService {
    private final RentalProvider rentals;
    private final PricingService pricing;
    public PartnerRentalService(RentalProvider rentals, PricingService pricing) {
        this.rentals = rentals;
        this.pricing = pricing;
    }

    public List<PartnerRentalView> bookings(ActorContext actor) {
        return rentals.bookingsAtPoint(DraftAccess.partnerPoint(actor)).stream().map(PartnerRentalView::from).toList();
    }

    public PartnerOperationView issue(ActorContext actor, IssueRequest request) {
        String pointCode = DraftAccess.partnerPoint(actor);
        if (request.bookingCode() == null || !request.bookingCode().matches("[0-9]{6}")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "bookingCode must contain six digits.");
        }
        var booked = rentals.bookingForIssue(request.bookingCode(), pointCode).orElseThrow(DraftAccess::notFound);
        var issued = rentals.issuedExample(booked);
        return new PartnerOperationView(PartnerRentalView.from(issued), new KitView(issued.kitCode(), null, KitStatus.IN_RENT));
    }

    public PartnerOperationView acceptReturn(ActorContext actor, ReturnRequest request) {
        String pointCode = DraftAccess.partnerPoint(actor);
        DraftAccess.requireNonblank(request.kitCode(), "kitCode");
        var issued = rentals.activeForReturn(request.kitCode()).orElseThrow(DraftAccess::notFound);
        var returned = rentals.returnedExample(issued, pointCode, pricing.quoteForReturn(issued));
        return new PartnerOperationView(PartnerRentalView.from(returned),
                new KitView(returned.kitCode(), pointCode, KitStatus.NEEDS_SANITATION));
    }
}
