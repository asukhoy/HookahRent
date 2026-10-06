package ru.dobryaki.dymsher.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Граница доверия TB-1 (threat-model.md): всё, что не разрешено явно, запрещено (SR-DS-04).
 * Пока открыты только действия без входа и признак работоспособности. Проверка JWT и правила
 * ролей добавляются вместе с операциями клиента, партнёра и администратора (D-01).
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // API без cookie-сессий: токен будет передаваться в заголовке Authorization
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // ответ об ошибке формирует Spring Boot; подробности скрыты настройками server.error
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/api/points").permitAll()
                        // описание API включено только в профиле dev; в остальных профилях эти пути отвечают 404
                        .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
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
