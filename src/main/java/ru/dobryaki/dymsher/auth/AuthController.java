package ru.dobryaki.dymsher.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.dobryaki.dymsher.security.ActorContext;
import ru.dobryaki.dymsher.shared.api.ApiError;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Accounts", description = "Registration responses and example account identities.")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a client",
            description = "Checks required fields and 18+ confirmation, then returns a fixed client example. "
                    + "Submitted contacts and password are not stored.")
    @ApiResponse(responseCode = "201", description = "Fixed demo client account", content = @Content(
            schema = @Schema(implementation = AccountView.class), examples = @ExampleObject(value = """
                    {"id":1,"email":"client@demo.dymsher","phone":"+70000000001","role":"CLIENT",
                     "status":"ACTIVE","adultConfirmed":true,"hasDebt":false,"partnerPointCode":null}
                    """)))
    @ApiResponse(responseCode = "400", description = "Missing field or adult confirmation",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public AccountView register(@RequestBody RegisterRequest request) {
        return auth.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Select a demo identity",
            description = "Selects client, partner A, partner B or administrator by their demo email. Any nonblank password "
                    + "is accepted and ignored. Returns a fixed Bearer token; it is not a JWT and has no expiry.")
    @ApiResponse(responseCode = "200", description = "Demo token and account", content = @Content(
            schema = @Schema(implementation = LoginResponse.class), examples = @ExampleObject(value = """
                    {"tokenType":"Bearer","accessToken":"demo-client","account":{"id":1,
                     "email":"client@demo.dymsher","phone":"+70000000001","role":"CLIENT",
                     "status":"ACTIVE","adultConfirmed":true,"hasDebt":false,"partnerPointCode":null}}
                    """)))
    @ApiResponse(responseCode = "400", description = "Invalid input or unknown demo email",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public LoginResponse login(@RequestBody LoginRequest request) {
        return auth.login(request);
    }

    @GetMapping("/me")
    @Operation(summary = "Get the current demo account",
            description = "Returns the example account selected by the Bearer token.",
            security = @SecurityRequirement(name = "exampleBearer"))
    @ApiResponse(responseCode = "200", description = "Current demo account")
    @ApiResponse(responseCode = "401", description = "Missing or unknown token",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public AccountView me(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor) {
        return auth.currentAccount(actor);
    }
}
