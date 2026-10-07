package ru.dobryaki.dymsher.audit;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiException;
import ru.dobryaki.dymsher.shared.api.DraftAccess;
import ru.dobryaki.dymsher.shared.model.Role;

@Service
public class AuditService {
    private final AuditProvider audit;

    public AuditService(AuditProvider audit) {
        this.audit = audit;
    }

    public List<AuditEventView> list(ActorContext actor) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        return audit.list();
    }

    public AuditEventView preview(ActorContext actor, AuditPreviewRequest request) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        if (request == null || request.action() == null || request.objectType() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Audit action and object type are required.");
        }
        DraftAccess.requireNonblank(request.objectCode(), "objectCode");
        DraftAccess.requireNonblank(request.reason(), "reason");
        return audit.preview(actor.id(), request);
    }
}
