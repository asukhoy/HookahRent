package ru.dobryaki.dymsher;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.web.bind.annotation.*;

import ru.dobryaki.dymsher.Accounts.*;
import ru.dobryaki.dymsher.admin.catalog.*;

@RestController
class AccountsController {
    private final Accounts service;

    AccountsController(Accounts service) {
        this.service = service;
    }

    @PostMapping("/api/auth/register")
    @SecurityRequirements
    @Operation(
            summary = "Зарегистрировать клиента 18+",
            tags = {"01 · Общий доступ"})
    public Object register(@RequestBody Registration r, HttpServletRequest request) {
        return service.register(r, request);
    }

    @GetMapping("/api/auth/me")
    @Operation(
            summary = "Текущая учётная запись",
            tags = {"02 · Аккаунт"})
    public Object me() {
        return service.me();
    }

    @PostMapping("/api/auth/login")
    @SecurityRequirements
    @Operation(
            summary = "Войти и получить JWT на 60 минут",
            tags = {"01 · Общий доступ"})
    public Object login(@RequestBody Login input, HttpServletRequest request) {
        return service.login(input, request);
    }
}
