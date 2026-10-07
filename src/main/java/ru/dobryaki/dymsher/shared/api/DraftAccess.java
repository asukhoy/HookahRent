package ru.dobryaki.dymsher.shared.api;


import org.springframework.http.HttpStatus;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.model.Role;

/** Service-layer guards, including direct service calls outside HTTP controllers. */
public final class DraftAccess {
    private DraftAccess() { }

    public static void requireRole(ActorContext actor, Role role) {
        if (actor == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_REQUIRED", "A Bearer token is required.");
        }
        if (actor.role() != role) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCESS_DENIED", "This operation is unavailable to this demo role.");
        }
    }

    public static String partnerPoint(ActorContext actor) {
        requireRole(actor, Role.PARTNER);
        if (actor.partnerPointCode() == null || actor.partnerPointCode().isBlank()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "POINT_ASSIGNMENT_REQUIRED", "The demo partner needs a point assignment.");
        }
        return actor.partnerPointCode();
    }

    public static void requireNonblank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", field + " is required.");
        }
    }

    public static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "The requested resource is unavailable.");
    }
}
