package ru.dobryaki.dymsher.admin.account;

import io.swagger.v3.oas.annotations.media.Schema;
import ru.dobryaki.dymsher.auth.AccountView;
import ru.dobryaki.dymsher.shared.model.AccountStatus;
import ru.dobryaki.dymsher.shared.model.Role;

@Schema(description = "Administrator account snapshot, without passwords or tokens. Commands return previews only.")
public record AdminAccountView(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "1") long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "client@demo.dymsher") String email,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "+70000000001") String phone,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Role role,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) AccountStatus status,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean adultConfirmed,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean hasDebt,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, nullable = true,
                description = "Assigned point for a partner; null for client and administrator accounts.", example = "PT-0001")
        String partnerPointCode) {

    public static AdminAccountView from(AccountView account) {
        return new AdminAccountView(account.id(), account.email(), account.phone(), account.role(),
                account.status(), account.adultConfirmed(), account.hasDebt(), account.partnerPointCode());
    }

    public AdminAccountView withStatus(AccountStatus nextStatus) {
        return new AdminAccountView(id, email, phone, role, nextStatus, adultConfirmed, hasDebt, partnerPointCode);
    }

    public AdminAccountView withDebt(boolean nextHasDebt) {
        return new AdminAccountView(id, email, phone, role, status, adultConfirmed, nextHasDebt, partnerPointCode);
    }

    public AdminAccountView withPartnerPoint(String nextPointCode) {
        return new AdminAccountView(id, email, phone, role, status, adultConfirmed, hasDebt, nextPointCode);
    }
}
