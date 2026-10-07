package ru.dobryaki.dymsher.admin.catalog;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import ru.dobryaki.dymsher.kit.KitProvider;
import ru.dobryaki.dymsher.point.PointService;
import ru.dobryaki.dymsher.rental.RentalProvider;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiException;
import ru.dobryaki.dymsher.shared.api.DraftAccess;
import ru.dobryaki.dymsher.shared.model.KitStatus;
import ru.dobryaki.dymsher.shared.model.Role;
import ru.dobryaki.dymsher.shared.model.RentalStatus;
import ru.dobryaki.dymsher.tariff.TariffService;

/** Validated draft administration; no writes, authentication processing or rental state machine. */
@Service
public class AdminCatalogService {
    private static final Set<KitStatus> MANAGEABLE_STATES =
            Set.of(KitStatus.READY, KitStatus.NEEDS_SANITATION, KitStatus.REPAIR);
    private final PointService points;
    private final TariffService tariffs;
    private final KitProvider kits;
    private final RentalProvider rentals;

    public AdminCatalogService(PointService points, TariffService tariffs, KitProvider kits,
            RentalProvider rentals) {
        this.points = points;
        this.tariffs = tariffs;
        this.kits = kits;
        this.rentals = rentals;
    }

    public List<AdminPointView> listPoints(ActorContext actor) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        return points.list().stream().map(AdminPointView::from).toList();
    }

    public AdminPointView detailPoint(ActorContext actor, String code) {
        return listPoints(actor).stream().filter(point -> point.code().equals(code))
                .findFirst().orElseThrow(DraftAccess::notFound);
    }

    public AdminPointView createPoint(ActorContext actor, CreatePointRequest request) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        requireRequest(request);
        code(request.code(), "code", "PT-[0-9]{4}");
        DraftAccess.requireNonblank(request.name(), "name");
        DraftAccess.requireNonblank(request.address(), "address");
        DraftAccess.requireNonblank(request.reason(), "reason");
        if (listPoints(actor).stream().anyMatch(point -> point.code().equals(request.code()))) {
            throw duplicate("point");
        }
        return new AdminPointView(request.code(), request.name(), request.address(), true, 0);
    }

    public AdminPointView updatePoint(ActorContext actor, String code, UpdatePointRequest request) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        requireRequest(request);
        DraftAccess.requireNonblank(request.name(), "name");
        DraftAccess.requireNonblank(request.address(), "address");
        required(request.active(), "active");
        DraftAccess.requireNonblank(request.reason(), "reason");
        var before = detailPoint(actor, code);
        return new AdminPointView(before.code(), request.name(), request.address(), request.active(), before.readyKits());
    }

    public List<AdminKitView> listKits(ActorContext actor) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        var localKits = points.list().stream().flatMap(point -> kits.listAtPoint(point.code()).stream())
                .map(AdminKitView::from);
        var unlocatedKits = rentals.list().stream()
                .filter(rental -> rental.status() == RentalStatus.ACTIVE || rental.status() == RentalStatus.OVERDUE)
                .map(rental -> new AdminKitView(rental.kitCode(), null,
                        rental.status() == RentalStatus.OVERDUE ? KitStatus.LOST : KitStatus.IN_RENT));
        return Stream.concat(localKits, unlocatedKits).toList();
    }

    public AdminKitView detailKit(ActorContext actor, String code) {
        return listKits(actor).stream().filter(kit -> kit.code().equals(code))
                .findFirst().orElseThrow(DraftAccess::notFound);
    }

    public AdminKitView createKit(ActorContext actor, CreateKitRequest request) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        requireRequest(request);
        code(request.code(), "code", "KIT-[0-9]{4}");
        code(request.pointCode(), "pointCode", "PT-[0-9]{4}");
        DraftAccess.requireNonblank(request.reason(), "reason");
        detailPoint(actor, request.pointCode());
        if (listKits(actor).stream().anyMatch(kit -> kit.code().equals(request.code()))) {
            throw duplicate("kit");
        }
        return new AdminKitView(request.code(), request.pointCode(), KitStatus.NEEDS_SANITATION);
    }

    public AdminKitView updateKit(ActorContext actor, String code, UpdateKitRequest request) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        requireRequest(request);
        required(request.status(), "status");
        DraftAccess.requireNonblank(request.reason(), "reason");
        var before = detailKit(actor, code);
        if (before.pointCode() == null || !MANAGEABLE_STATES.contains(before.status())
                || !MANAGEABLE_STATES.contains(request.status())) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_KIT_STATE",
                    "Only local READY, NEEDS_SANITATION or REPAIR examples can be managed with these statuses.");
        }
        return new AdminKitView(before.code(), before.pointCode(), request.status());
    }

    public List<AdminTariffView> listTariffs(ActorContext actor) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        return tariffs.list().stream().map(AdminTariffView::from).toList();
    }

    public AdminTariffView detailTariff(ActorContext actor, String code) {
        return listTariffs(actor).stream().filter(tariff -> tariff.code().equals(code))
                .findFirst().orElseThrow(DraftAccess::notFound);
    }

    public AdminTariffView createTariff(ActorContext actor, CreateTariffRequest request) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        requireRequest(request);
        code(request.code(), "code", "TF-[A-Z0-9]+(-[A-Z0-9]+)*");
        tariff(request.name(), request.currency(), request.hourlyRate(), request.costCap(),
                request.maxDurationHours(), request.lossFee(), request.lateReturnFee(), request.reason());
        if (listTariffs(actor).stream().anyMatch(tariff -> tariff.code().equals(request.code()))) {
            throw duplicate("tariff");
        }
        return new AdminTariffView(request.code(), request.name(), request.currency(), request.hourlyRate(),
                request.costCap(), request.maxDurationHours(), request.lossFee(), request.lateReturnFee(), true);
    }

    public AdminTariffView updateTariff(ActorContext actor, String code, UpdateTariffRequest request) {
        DraftAccess.requireRole(actor, Role.ADMIN);
        requireRequest(request);
        tariff(request.name(), request.currency(), request.hourlyRate(), request.costCap(),
                request.maxDurationHours(), request.lossFee(), request.lateReturnFee(), request.reason());
        required(request.active(), "active");
        var before = detailTariff(actor, code);
        return new AdminTariffView(before.code(), request.name(), request.currency(), request.hourlyRate(),
                request.costCap(), request.maxDurationHours(), request.lossFee(), request.lateReturnFee(), request.active());
    }

    private static void tariff(String name, String currency, BigDecimal hourlyRate, BigDecimal costCap,
            Integer maxDurationHours, BigDecimal lossFee, BigDecimal lateReturnFee, String reason) {
        DraftAccess.requireNonblank(name, "name");
        code(currency, "currency", "[A-Z]{3}");
        nonnegative(hourlyRate, "hourlyRate");
        if (hourlyRate.signum() == 0) {
            throw invalid("hourlyRate must be greater than zero.");
        }
        nonnegative(costCap, "costCap");
        if (costCap.compareTo(hourlyRate) < 0) {
            throw invalid("costCap must be greater than or equal to hourlyRate.");
        }
        required(maxDurationHours, "maxDurationHours");
        if (maxDurationHours <= 0) {
            throw invalid("maxDurationHours must be greater than zero.");
        }
        nonnegative(lossFee, "lossFee");
        nonnegative(lateReturnFee, "lateReturnFee");
        DraftAccess.requireNonblank(reason, "reason");
    }

    private static void code(String value, String field, String pattern) {
        DraftAccess.requireNonblank(value, field);
        if (!value.matches(pattern)) {
            throw invalid(field + " has an invalid format.");
        }
    }

    private static void nonnegative(BigDecimal value, String field) {
        required(value, field);
        if (value.signum() < 0) {
            throw invalid(field + " must not be negative.");
        }
    }

    private static void required(Object value, String field) {
        if (value == null) {
            throw invalid(field + " is required.");
        }
    }

    private static void requireRequest(Object request) {
        required(request, "request body");
    }

    private static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", message);
    }

    private static ApiException duplicate(String kind) {
        return new ApiException(HttpStatus.CONFLICT, "DUPLICATE_CODE", "An example " + kind + " with this code already exists.");
    }
}
