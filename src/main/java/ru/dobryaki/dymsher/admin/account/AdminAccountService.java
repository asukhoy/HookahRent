package ru.dobryaki.dymsher.admin.account;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import ru.dobryaki.dymsher.auth.AccountProvider;
import ru.dobryaki.dymsher.point.PointService;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiException;
import ru.dobryaki.dymsher.shared.api.DraftAccess;
import ru.dobryaki.dymsher.shared.model.AccountStatus;
import ru.dobryaki.dymsher.shared.model.Role;

/**
 * Administrator communication scaffolding. Each command returns an independent preview;
 * it does not alter account lists, /api/auth/me, authentication, assignments or actual debts.
 */
@Service
public class AdminAccountService {
    private final AccountProvider identities;
    private final PointService points;

    public AdminAccountService(AccountProvider identities, PointService points) {
        this.identities = identities;
        this.points = points;
    }

    public List<AdminAccountView> list(ActorContext actor) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        return operationalRecords();
    }

    public AdminAccountView detail(ActorContext actor, long id) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        return find(id);
    }

    public AdminAccountView createPartner(ActorContext actor, CreatePartnerRequest request) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        requireBody(request);
        DraftAccess.requireNonblank(request.email(), "email");
        DraftAccess.requireNonblank(request.phone(), "phone");
        DraftAccess.requireNonblank(request.reason(), "reason");
        String email = request.email().strip().toLowerCase(Locale.ROOT);
        if (!email.matches("[^\\s@]+@[^\\s@]+")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "email must have a valid format.");
        }
        String pointCode = requirePoint(request.partnerPointCode());
        if (identities.findByEmail(email).isPresent()
                || operationalRecords().stream().anyMatch(account -> account.email().equalsIgnoreCase(email))) {
            throw new ApiException(HttpStatus.CONFLICT, "ACCOUNT_ALREADY_EXISTS", "The email belongs to an existing example account.");
        }
        return new AdminAccountView(5, email, request.phone().strip(), Role.PARTNER,
                AccountStatus.ACTIVE, true, false, pointCode);
    }

    public AdminAccountView assignPartner(ActorContext actor, long id, AssignPartnerRequest request) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        requireBody(request);
        DraftAccess.requireNonblank(request.reason(), "reason");
        String pointCode = requirePoint(request.pointCode());
        AdminAccountView account = find(id);
        if (account.role() != Role.PARTNER) {
            throw conflict("Only a PARTNER account can receive a point assignment.");
        }
        return account.withPartnerPoint(pointCode);
    }

    public AdminAccountView block(ActorContext actor, long id, AdminReasonRequest request) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        requireReason(request);
        AdminAccountView account = find(id);
        if (account.role() == Role.ADMIN) {
            throw conflict("Blocking an administrator is unavailable in the draft.");
        }
        if (account.status() != AccountStatus.ACTIVE) {
            throw conflict("Only an ACTIVE fixture can be blocked.");
        }
        return account.withStatus(AccountStatus.BLOCKED);
    }

    public AdminAccountView unblock(ActorContext actor, long id, AdminReasonRequest request) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        requireReason(request);
        AdminAccountView account = find(id);
        if (account.status() != AccountStatus.BLOCKED) {
            throw conflict("Only a BLOCKED fixture can be unblocked.");
        }
        return account.withStatus(AccountStatus.ACTIVE);
    }

    public AdminAccountView clearDebt(ActorContext actor, long id, AdminReasonRequest request) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        requireReason(request);
        AdminAccountView account = find(id);
        if (account.role() != Role.CLIENT || !account.hasDebt()) {
            throw conflict("Debt clearance requires a CLIENT account with an outstanding simulated debt.");
        }
        return account.withDebt(false);
    }

    private List<AdminAccountView> operationalRecords() {
        var identities = this.identities.demoAccounts().stream().map(AdminAccountView::from)
                .map(account -> account.id() == 1 ? account.withDebt(true) : account);
        var blockedClient = new AdminAccountView(6, "blocked-client@demo.dymsher", "+70000000006",
                Role.CLIENT, AccountStatus.BLOCKED, true, false, null);
        return Stream.concat(identities, Stream.of(blockedClient)).toList();
    }

    private AdminAccountView find(long id) {
        return operationalRecords().stream().filter(account -> account.id() == id)
                .findFirst().orElseThrow(DraftAccess::notFound);
    }

    private String requirePoint(String value) {
        DraftAccess.requireNonblank(value, "pointCode");
        String pointCode = value.strip();
        if (points.list().stream().noneMatch(point -> point.code().equals(pointCode))) {
            throw DraftAccess.notFound();
        }
        return pointCode;
    }

    private static void requireReason(AdminReasonRequest request) {
        requireBody(request);
        DraftAccess.requireNonblank(request.reason(), "reason");
    }

    private static void requireBody(Object request) {
        if (request == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "A request body is required.");
        }
    }

    private static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, "INVALID_ACCOUNT_STATE", message);
    }
}
