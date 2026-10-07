package ru.dobryaki.dymsher.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import ru.dobryaki.dymsher.shared.model.AccountStatus;
import ru.dobryaki.dymsher.shared.model.Role;

@Schema(description = "Account response without password fields.")
public record AccountView(
        @Schema(example = "1") long id,
        @Schema(example = "client@demo.dymsher") String email,
        @Schema(example = "+70000000001") String phone,
        Role role,
        AccountStatus status,
        boolean adultConfirmed,
        boolean hasDebt,
        @Schema(nullable = true, description = "Assigned point for a partner; null for other roles.", example = "PT-0001")
        String partnerPointCode) {
}
