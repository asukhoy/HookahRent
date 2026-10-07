package ru.dobryaki.dymsher.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenAPI openApi() {
        return new OpenAPI().info(new Info().title("ДымШер API").version("0.1.0-SNAPSHOT")
                .description("Runnable service with example responses for accounts, public catalog, rentals, partner operations and network administration. Lifecycle and administrative responses include independent snapshots and a dummy audit; no changes are stored. "
                        + "Registration returns an example account without storage; login ignores passwords "
                        + "and returns an example Bearer token."))
                .components(new Components().addSecuritySchemes("exampleBearer", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("example token")
                        .description("Use demo-client, demo-partner, demo-partner-b or demo-admin from the login response.")));
    }
}
