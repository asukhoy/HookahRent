package ru.dobryaki.dymsher.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import ru.dobryaki.dymsher.auth.AccountProvider;
import ru.dobryaki.dymsher.security.ExampleBearerFilter;
import ru.dobryaki.dymsher.shared.api.ApiErrorWriter;

/** Public API documentation and example actor roles for the runnable service. */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, AccountProvider accounts, ApiErrorWriter errors)
            throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new ExampleBearerFilter(accounts, errors), AnonymousAuthenticationFilter.class)
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, error) -> errors.write(response,
                                HttpStatus.UNAUTHORIZED, "AUTHENTICATION_REQUIRED", "An example Bearer token is required."))
                        .accessDeniedHandler((request, response, error) -> errors.write(response,
                                HttpStatus.FORBIDDEN, "ACCESS_DENIED", "This operation is unavailable to this demo role.")))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/api/points", "/api/tariffs",
                                "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/partner/**").hasRole("PARTNER")
                        .requestMatchers("/api/bookings/**", "/api/rentals/**").hasRole("CLIENT")
                        .anyRequest().denyAll());
        return http.build();
    }

    /** Пользователей в памяти нет, поэтому Spring Boot не создаёт учётную запись с паролем по умолчанию. */
    @Bean
    UserDetailsService userDetailsService() {
        return username -> {
            throw new UsernameNotFoundException("Unknown user");
        };
    }
}
