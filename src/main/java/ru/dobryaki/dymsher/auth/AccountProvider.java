package ru.dobryaki.dymsher.auth;

import java.util.List;
import java.util.Optional;
import ru.dobryaki.dymsher.security.ActorContext;

/** Account source for identity selection and account responses. */
public interface AccountProvider {

    List<AccountView> demoAccounts();

    Optional<AccountView> findByEmail(String email);

    Optional<AccountView> findById(long id);

    Optional<ActorContext> actorForToken(String token);

    String tokenFor(AccountView account);
}
