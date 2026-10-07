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
    @ApiResponse(responseCode = "201", description = "Fixed demo client account", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = AccountView.class), examples = @ExampleObject(value = """
                    {"id":1,"email":"client@demo.dymsher","phone":"+70000000001","role":"CLIENT",
                     "status":"ACTIVE","adultConfirmed":true,"hasDebt":false,"partnerPointCode":null}
                    """)))
    @ApiResponse(responseCode = "400", description = "Missing field or adult confirmation",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"email is required.\"}")))
    public AccountView register(@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = RegisterRequest.class), examples = @ExampleObject(value = """
                    {
                      "email": "client@demo.dymsher",
                      "phone": "+70000000001",
                      "password": "demo-password",
                      "adultConfirmed": true
                    }
                    """))) @RequestBody RegisterRequest request) {
        return auth.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Select a demo identity",
            description = "Selects client, partner A, partner B or administrator by their demo email. Any nonblank password "
                    + "is accepted and ignored. Returns a fixed Bearer token; it is not a JWT and has no expiry.")
    @ApiResponse(responseCode = "200", description = "Demo token and account", content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = LoginResponse.class), examples = {
                @ExampleObject(name = "client", value = """
                        {
                          "tokenType": "Bearer",
                          "accessToken": "demo-client",
                          "account": {
                            "id": 1,
                            "email": "client@demo.dymsher",
                            "phone": "+70000000001",
                            "role": "CLIENT",
                            "status": "ACTIVE",
                            "adultConfirmed": true,
                            "hasDebt": false,
                            "partnerPointCode": null
                          }
                        }
                        """),
                @ExampleObject(name = "partnerA", value = """
                        {
                          "tokenType": "Bearer",
                          "accessToken": "demo-partner",
                          "account": {
                            "id": 2,
                            "email": "partner@demo.dymsher",
                            "phone": "+70000000002",
                            "role": "PARTNER",
                            "status": "ACTIVE",
                            "adultConfirmed": true,
                            "hasDebt": false,
                            "partnerPointCode": "PT-0001"
                          }
                        }
                        """),
                @ExampleObject(name = "partnerB", value = """
                        {
                          "tokenType": "Bearer",
                          "accessToken": "demo-partner-b",
                          "account": {
                            "id": 4,
                            "email": "partner-b@demo.dymsher",
                            "phone": "+70000000004",
                            "role": "PARTNER",
                            "status": "ACTIVE",
                            "adultConfirmed": true,
                            "hasDebt": false,
                            "partnerPointCode": "PT-0002"
                          }
                        }
                        """),
                @ExampleObject(name = "admin", value = """
                        {
                          "tokenType": "Bearer",
                          "accessToken": "demo-admin",
                          "account": {
                            "id": 3,
                            "email": "admin@demo.dymsher",
                            "phone": "+70000000003",
                            "role": "ADMIN",
                            "status": "ACTIVE",
                            "adultConfirmed": true,
                            "hasDebt": false,
                            "partnerPointCode": null
                          }
                        }
                        """)
            }))
    @ApiResponse(responseCode = "400", description = "Invalid input or unknown demo email",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"email is required.\"}")))
    public LoginResponse login(@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = LoginRequest.class), examples = {
                @ExampleObject(name = "client", value = """
                        {
                          "email": "client@demo.dymsher",
                          "password": "demo-password"
                        }
                        """),
                @ExampleObject(name = "partnerA", value = """
                        {
                          "email": "partner@demo.dymsher",
                          "password": "demo-password"
                        }
                        """),
                @ExampleObject(name = "partnerB", value = """
                        {
                          "email": "partner-b@demo.dymsher",
                          "password": "demo-password"
                        }
                        """),
                @ExampleObject(name = "admin", value = """
                        {
                          "email": "admin@demo.dymsher",
                          "password": "demo-password"
                        }
                        """)
            })) @RequestBody LoginRequest request) {
        return auth.login(request);
    }

    @GetMapping("/me")
    @Operation(summary = "Get the current demo account",
            description = "Returns the example account selected by the Bearer token.",
            security = @SecurityRequirement(name = "exampleBearer"))
    @ApiResponse(responseCode = "200", description = "Current demo account", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AccountView.class), examples = {
                @ExampleObject(name = "client", value = """
                        {
                          "id": 1,
                          "email": "client@demo.dymsher",
                          "phone": "+70000000001",
                          "role": "CLIENT",
                          "status": "ACTIVE",
                          "adultConfirmed": true,
                          "hasDebt": false,
                          "partnerPointCode": null
                        }
                        """),
                @ExampleObject(name = "partnerA", value = """
                        {
                          "id": 2,
                          "email": "partner@demo.dymsher",
                          "phone": "+70000000002",
                          "role": "PARTNER",
                          "status": "ACTIVE",
                          "adultConfirmed": true,
                          "hasDebt": false,
                          "partnerPointCode": "PT-0001"
                        }
                        """),
                @ExampleObject(name = "partnerB", value = """
                        {
                          "id": 4,
                          "email": "partner-b@demo.dymsher",
                          "phone": "+70000000004",
                          "role": "PARTNER",
                          "status": "ACTIVE",
                          "adultConfirmed": true,
                          "hasDebt": false,
                          "partnerPointCode": "PT-0002"
                        }
                        """),
                @ExampleObject(name = "admin", value = """
                        {
                          "id": 3,
                          "email": "admin@demo.dymsher",
                          "phone": "+70000000003",
                          "role": "ADMIN",
                          "status": "ACTIVE",
                          "adultConfirmed": true,
                          "hasDebt": false,
                          "partnerPointCode": null
                        }
                        """)
            }))
    @ApiResponse(responseCode = "401", description = "Missing or unknown token",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class), examples = @ExampleObject(value = "{\"code\":\"AUTHENTICATION_REQUIRED\",\"message\":\"An example Bearer token is required.\"}")))
    public AccountView me(@Parameter(hidden = true) @AuthenticationPrincipal ActorContext actor) {
        return auth.currentAccount(actor);
    }
}
