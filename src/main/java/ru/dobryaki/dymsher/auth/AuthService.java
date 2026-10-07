package ru.dobryaki.dymsher.auth;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiException;

/** Validates request fields and selects example accounts. */
@Service
public class AuthService {

    private final AccountProvider accounts;

    public AuthService(AccountProvider accounts) {
        this.accounts = accounts;
    }

    public AccountView register(RegisterRequest request) {
        requireEmail(request.email());
        requireNonblank(request.phone(), "phone");
        requireNonblank(request.password(), "password");
        if (!Boolean.TRUE.equals(request.adultConfirmed())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "ADULT_CONFIRMATION_REQUIRED",
                    "adultConfirmed must be true.");
        }
        return accounts.findById(1).orElseThrow(() -> new IllegalStateException("Example client account is missing."));
    }

    public LoginResponse login(LoginRequest request) {
        requireEmail(request.email());
        requireNonblank(request.password(), "password");
        AccountView account = accounts.findByEmail(request.email()).orElseThrow(() -> new ApiException(
                HttpStatus.BAD_REQUEST, "DEMO_ACCOUNT_NOT_FOUND",
                "Use client@demo.dymsher, partner@demo.dymsher, partner-b@demo.dymsher or admin@demo.dymsher."));
        return new LoginResponse("Bearer", accounts.tokenFor(account), account);
    }

    public AccountView currentAccount(ActorContext actor) {
        if (actor == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "AUTHENTICATION_REQUIRED",
                    "A Bearer token is required.");
        }
        return accounts.findById(actor.id()).orElseThrow(() -> new ApiException(
                HttpStatus.UNAUTHORIZED, "DEMO_ACCOUNT_NOT_FOUND", "The example account was not found."));
    }

    private static void requireEmail(String email) {
        requireNonblank(email, "email");
        if (!email.strip().matches("[^\\s@]+@[^\\s@]+")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "email must have a valid format.");
        }
    }

    private static void requireNonblank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", field + " is required.");
        }
    }
}
