package ru.dobryaki.dymsher.audit;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Entity category; partners are accounts. objectCode contains the public code or a decimal account ID.")
public enum AuditObjectType {
    POINT,
    KIT,
    TARIFF,
    ACCOUNT
}
