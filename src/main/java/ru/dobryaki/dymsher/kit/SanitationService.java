package ru.dobryaki.dymsher.kit;

import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiException;
import ru.dobryaki.dymsher.shared.api.DraftAccess;
import ru.dobryaki.dymsher.shared.model.KitStatus;
import ru.dobryaki.dymsher.shared.model.SanitationResult;

@Service
public class SanitationService {
    private static final Instant SANITIZED_AT = Instant.parse("2026-01-15T12:30:00Z");
    private final KitProvider kits;
    public SanitationService(KitProvider kits) { this.kits = kits; }

    public SanitationView record(ActorContext actor, String kitCode, SanitationRequest request) {
        String pointCode = DraftAccess.partnerPoint(actor);
        if (request.result() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "result is required.");
        }
        if (request.result() == SanitationResult.DAMAGED) {
            DraftAccess.requireNonblank(request.comment(), "comment");
        }
        var candidate = kits.sanitationCandidate(kitCode, pointCode).orElseThrow(DraftAccess::notFound);
        if (candidate.status() != KitStatus.NEEDS_SANITATION) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_KIT_STATE", "Only a NEEDS_SANITATION fixture can be processed.");
        }
        KitStatus status = request.result() == SanitationResult.CLEANED ? KitStatus.READY : KitStatus.REPAIR;
        return new SanitationView(5001, new KitView(kitCode, pointCode, status), request.result(),
                SANITIZED_AT, request.comment());
    }
}
