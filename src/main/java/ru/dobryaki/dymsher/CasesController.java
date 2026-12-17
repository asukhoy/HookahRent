package ru.dobryaki.dymsher;

import io.swagger.v3.oas.annotations.Operation;

import org.springframework.web.bind.annotation.*;

import ru.dobryaki.dymsher.Cases.*;
import ru.dobryaki.dymsher.admin.catalog.*;

@RestController
class CasesController {
    private final Cases service;

    CasesController(Cases service) {
        this.service = service;
    }

    @PostMapping("/api/rentals/{id}/disputes")
    @Operation(
            summary = "Открыть спор по своей аренде",
            tags = {"03 · Клиент"})
    public Object open(@PathVariable long id, @RequestBody Complaint request) {
        return service.open(id, request);
    }

    @GetMapping("/api/disputes")
    @Operation(
            summary = "Мои споры и ответы",
            tags = {"03 · Клиент"})
    public Object mine() {
        return service.mine();
    }

    @GetMapping("/api/admin/disputes")
    @Operation(
            summary = "Споры по сети",
            tags = {"05 · Администратор"})
    public Object disputes() {
        return service.disputes();
    }

    @GetMapping("/api/admin/rentals")
    @Operation(
            summary = "Все аренды без кодов выдачи",
            tags = {"05 · Администратор"})
    public Object rentals() {
        return service.rentals();
    }

    @GetMapping("/api/admin/security-events")
    @Operation(
            summary = "Журнал входов и отказов",
            tags = {"05 · Администратор"})
    public Object security() {
        return service.security();
    }

    @PostMapping("/api/admin/disputes/{id}/resolve")
    @Operation(
            summary = "Рассмотреть спор и при необходимости исправить возврат",
            tags = {"05 · Администратор"})
    public Object resolve(@PathVariable long id, @RequestBody Decision request) {
        return service.resolve(id, request);
    }

    @PostMapping("/api/admin/rentals/{id}/close")
    @Operation(
            summary = "Принудительно завершить аренду",
            tags = {"05 · Администратор"})
    public Object close(@PathVariable long id, @RequestBody Closure request) {
        return service.close(id, request);
    }

    @PostMapping("/api/admin/kits/{code}/move")
    @Operation(
            summary = "Переместить свободный набор",
            tags = {"05 · Администратор"})
    public Object move(@PathVariable String code, @RequestBody Move request) {
        return service.move(code, request);
    }
}
