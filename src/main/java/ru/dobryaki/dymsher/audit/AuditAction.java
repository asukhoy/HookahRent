package ru.dobryaki.dymsher.audit;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Simulated administrator action recorded by the draft audit provider.")
public enum AuditAction {
    POINT_CREATED,
    POINT_UPDATED,
    KIT_CREATED,
    KIT_UPDATED,
    TARIFF_CREATED,
    TARIFF_UPDATED,
    PARTNER_CREATED,
    PARTNER_ASSIGNED,
    ACCOUNT_BLOCKED,
    ACCOUNT_UNBLOCKED,
    DEBT_CLEARED
}
