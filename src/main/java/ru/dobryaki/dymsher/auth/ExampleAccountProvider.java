package ru.dobryaki.dymsher.auth;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.model.AccountStatus;
import ru.dobryaki.dymsher.shared.model.Role;

/** Fixed example accounts returned by registration and login. */
@Component
public class ExampleAccountProvider implements AccountProvider {

    private static final List<AccountView> ACCOUNTS = List.of(
            new AccountView(1, "client@demo.dymsher", "+70000000001", Role.CLIENT,
                    AccountStatus.ACTIVE, true, false, null),
            new AccountView(2, "partner@demo.dymsher", "+70000000002", Role.PARTNER,
                    AccountStatus.ACTIVE, true, false, "PT-0001"),
            new AccountView(3, "admin@demo.dymsher", "+70000000003", Role.ADMIN,
                    AccountStatus.ACTIVE, true, false, null),
            new AccountView(4, "partner-b@demo.dymsher", "+70000000004", Role.PARTNER,
                    AccountStatus.ACTIVE, true, false, "PT-0002"));

    private static final Map<Long, String> TOKENS = Map.of(
            1L, "demo-client", 2L, "demo-partner", 3L, "demo-admin", 4L, "demo-partner-b");

    @Override
    public List<AccountView> demoAccounts() {
        return ACCOUNTS;
    }

    @Override
    public Optional<AccountView> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        String normalized = email.strip().toLowerCase(Locale.ROOT);
        return ACCOUNTS.stream().filter(account -> account.email().equals(normalized)).findFirst();
    }

    @Override
    public Optional<AccountView> findById(long id) {
        return ACCOUNTS.stream().filter(account -> account.id() == id).findFirst();
    }

    @Override
    public Optional<ActorContext> actorForToken(String token) {
        return ACCOUNTS.stream()
                .filter(account -> tokenFor(account).equals(token))
                .map(account -> new ActorContext(account.id(), account.role(), account.partnerPointCode()))
                .findFirst();
    }

    @Override
    public String tokenFor(AccountView account) {
        String token = TOKENS.get(account.id());
        if (token == null) {
            throw new IllegalArgumentException("No token exists for this example account.");
        }
        return token;
    }
}
