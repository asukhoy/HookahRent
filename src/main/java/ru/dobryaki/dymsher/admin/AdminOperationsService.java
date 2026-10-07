package ru.dobryaki.dymsher.admin;


import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import ru.dobryaki.dymsher.admin.account.AdminAccountService;
import ru.dobryaki.dymsher.admin.account.AdminAccountView;
import ru.dobryaki.dymsher.admin.account.AdminReasonRequest;
import ru.dobryaki.dymsher.admin.account.AssignPartnerRequest;
import ru.dobryaki.dymsher.admin.account.CreatePartnerRequest;
import ru.dobryaki.dymsher.admin.catalog.AdminCatalogService;
import ru.dobryaki.dymsher.admin.catalog.AdminPointView;
import ru.dobryaki.dymsher.admin.catalog.AdminKitView;
import ru.dobryaki.dymsher.admin.catalog.AdminTariffView;
import ru.dobryaki.dymsher.admin.catalog.CreatePointRequest;
import ru.dobryaki.dymsher.admin.catalog.UpdatePointRequest;
import ru.dobryaki.dymsher.admin.catalog.CreateKitRequest;
import ru.dobryaki.dymsher.admin.catalog.UpdateKitRequest;
import ru.dobryaki.dymsher.admin.catalog.CreateTariffRequest;
import ru.dobryaki.dymsher.admin.catalog.UpdateTariffRequest;
import ru.dobryaki.dymsher.audit.AuditAction;
import ru.dobryaki.dymsher.audit.AuditObjectType;
import ru.dobryaki.dymsher.audit.AuditPreviewRequest;
import ru.dobryaki.dymsher.audit.AuditService;
import ru.dobryaki.dymsher.security.ActorContext;

/** Composes feature snapshots and a dummy audit provider, without persistence or transactions. */
@Service
public class AdminOperationsService {
    private final AdminCatalogService catalog;
    private final AdminAccountService accounts;
    private final AuditService audit;

    public AdminOperationsService(AdminCatalogService catalog, AdminAccountService accounts, AuditService audit) {
        this.catalog = catalog;
        this.accounts = accounts;
        this.audit = audit;
    }

    public AdminPointOperationView createPoint(ActorContext actor, CreatePointRequest request) {
        var result = catalog.createPoint(actor, request);
        return new AdminPointOperationView(result, audit.preview(actor, new AuditPreviewRequest(
                AuditAction.POINT_CREATED, AuditObjectType.POINT, result.code(), request.reason(),
                Map.of(), snapshot(result))));
    }

    public AdminPointOperationView updatePoint(ActorContext actor, String code, UpdatePointRequest request) {
        var before = catalog.detailPoint(actor, code);
        var result = catalog.updatePoint(actor, code, request);
        return new AdminPointOperationView(result, audit.preview(actor, new AuditPreviewRequest(
                AuditAction.POINT_UPDATED, AuditObjectType.POINT, code, request.reason(),
                snapshot(before), snapshot(result))));
    }

    public AdminKitOperationView createKit(ActorContext actor, CreateKitRequest request) {
        var result = catalog.createKit(actor, request);
        return new AdminKitOperationView(result, audit.preview(actor, new AuditPreviewRequest(
                AuditAction.KIT_CREATED, AuditObjectType.KIT, result.code(), request.reason(), Map.of(), snapshot(result))));
    }

    public AdminKitOperationView updateKit(ActorContext actor, String code, UpdateKitRequest request) {
        var before = catalog.detailKit(actor, code);
        var result = catalog.updateKit(actor, code, request);
        return new AdminKitOperationView(result, audit.preview(actor, new AuditPreviewRequest(
                AuditAction.KIT_UPDATED, AuditObjectType.KIT, code, request.reason(), snapshot(before), snapshot(result))));
    }

    public AdminTariffOperationView createTariff(ActorContext actor, CreateTariffRequest request) {
        var result = catalog.createTariff(actor, request);
        return new AdminTariffOperationView(result, audit.preview(actor, new AuditPreviewRequest(
                AuditAction.TARIFF_CREATED, AuditObjectType.TARIFF, result.code(), request.reason(), Map.of(), snapshot(result))));
    }

    public AdminTariffOperationView updateTariff(ActorContext actor, String code, UpdateTariffRequest request) {
        var before = catalog.detailTariff(actor, code);
        var result = catalog.updateTariff(actor, code, request);
        return new AdminTariffOperationView(result, audit.preview(actor, new AuditPreviewRequest(
                AuditAction.TARIFF_UPDATED, AuditObjectType.TARIFF, code, request.reason(), snapshot(before), snapshot(result))));
    }

    public AdminAccountOperationView createPartner(ActorContext actor, CreatePartnerRequest request) {
        var result = accounts.createPartner(actor, request);
        return new AdminAccountOperationView(result, audit.preview(actor, new AuditPreviewRequest(
                AuditAction.PARTNER_CREATED, AuditObjectType.ACCOUNT, Long.toString(result.id()), request.reason(),
                Map.of(), snapshot(result))));
    }

    public AdminAccountOperationView assignPartner(ActorContext actor, long id, AssignPartnerRequest request) {
        var before = accounts.detail(actor, id);
        var result = accounts.assignPartner(actor, id, request);
        return new AdminAccountOperationView(result, audit.preview(actor, new AuditPreviewRequest(
                AuditAction.PARTNER_ASSIGNED, AuditObjectType.ACCOUNT, Long.toString(id), request.reason(),
                snapshot(before), snapshot(result))));
    }

    public AdminAccountOperationView block(ActorContext actor, long id, AdminReasonRequest request) {
        var before = accounts.detail(actor, id);
        var result = accounts.block(actor, id, request);
        return new AdminAccountOperationView(result, audit.preview(actor, new AuditPreviewRequest(
                AuditAction.ACCOUNT_BLOCKED, AuditObjectType.ACCOUNT, Long.toString(id), request.reason(),
                snapshot(before), snapshot(result))));
    }

    public AdminAccountOperationView unblock(ActorContext actor, long id, AdminReasonRequest request) {
        var before = accounts.detail(actor, id);
        var result = accounts.unblock(actor, id, request);
        return new AdminAccountOperationView(result, audit.preview(actor, new AuditPreviewRequest(
                AuditAction.ACCOUNT_UNBLOCKED, AuditObjectType.ACCOUNT, Long.toString(id), request.reason(),
                snapshot(before), snapshot(result))));
    }

    public AdminAccountOperationView clearDebt(ActorContext actor, long id, AdminReasonRequest request) {
        var before = accounts.detail(actor, id);
        var result = accounts.clearDebt(actor, id, request);
        return new AdminAccountOperationView(result, audit.preview(actor, new AuditPreviewRequest(
                AuditAction.DEBT_CLEARED, AuditObjectType.ACCOUNT, Long.toString(id), request.reason(),
                snapshot(before), snapshot(result))));
    }

    private static Map<String,Object> snapshot(AdminPointView point) {
        return fields("code", point.code(), "name", point.name(), "address", point.address(),
                "active", point.active(), "readyKits", point.readyKits());
    }

    private static Map<String,Object> snapshot(AdminKitView kit) {
        return fields("code", kit.code(), "pointCode", kit.pointCode(), "status", kit.status().name());
    }

    private static Map<String,Object> snapshot(AdminTariffView tariff) {
        return fields("code", tariff.code(), "name", tariff.name(), "currency", tariff.currency(),
                "hourlyRate", tariff.hourlyRate(), "costCap", tariff.costCap(), "maxDurationHours", tariff.maxDurationHours(),
                "lossFee", tariff.lossFee(), "lateReturnFee", tariff.lateReturnFee(), "active", tariff.active());
    }

    private static Map<String,Object> snapshot(AdminAccountView account) {
        // Only operational account fields belong in the audit snapshots; contacts are unnecessary.
        return fields("id", account.id(), "role", account.role().name(), "status", account.status().name(),
                "hasDebt", account.hasDebt(), "partnerPointCode", account.partnerPointCode());
    }

    private static Map<String,Object> fields(Object... entries) {
        var values = new LinkedHashMap<String,Object>();
        for (int i = 0; i < entries.length; i += 2) values.put((String) entries[i], entries[i+1]);
        return Collections.unmodifiableMap(values);
    }
}
