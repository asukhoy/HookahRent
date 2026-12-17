package ru.dobryaki.dymsher;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;

import org.springframework.web.bind.annotation.*;

import ru.dobryaki.dymsher.Rentals.*;
import ru.dobryaki.dymsher.admin.catalog.*;

@RestController
class RentalsController {
    private final Rentals service;

    RentalsController(Rentals service) {
        this.service = service;
    }

    @GetMapping("/api/rentals")
    @Operation(
            summary = "Моя история и текущая стоимость",
            tags = {"03 · Клиент"})
    public Object history(jakarta.servlet.http.HttpServletRequest request) {
        // History has a fixed ordering and no supported query parameters.
        Store.check(request.getQueryString() == null || request.getQueryString().isEmpty());
        return service.history();
    }

    @GetMapping("/api/rentals/{id}")
    @Operation(
            summary = "Посмотреть собственную аренду",
            tags = {"03 · Клиент"})
    public Object rental(@PathVariable long id) {
        return service.rental(id);
    }

    @PostMapping("/api/bookings")
    @Operation(
            summary = "Забронировать на 15 минут",
            tags = {"03 · Клиент"})
    public Object book(@RequestBody Booking input) {
        return service.book(input);
    }

    @PostMapping("/api/bookings/{id}/cancel")
    @Operation(
            summary = "Отменить свою бронь",
            tags = {"03 · Клиент"})
    public Object cancel(@PathVariable long id) {
        return service.cancel(id);
    }

    @GetMapping("/api/partner/bookings")
    @Operation(
            summary = "Действующие брони без секретных кодов",
            tags = {"04 · Партнёр"})
    @Parameter(
            name = "X-Point-Code",
            in = io.swagger.v3.oas.annotations.enums.ParameterIn.HEADER,
            description =
                    "Только для администратора. Укажите код точки, например PT-0001. Партнёру"
                            + " оставить пустым.")
    public Object bookings() {
        return service.bookings();
    }

    @GetMapping("/api/partner/kits")
    @Operation(
            summary = "Наборы точки",
            tags = {"04 · Партнёр"})
    @Parameter(
            name = "X-Point-Code",
            in = io.swagger.v3.oas.annotations.enums.ParameterIn.HEADER,
            description =
                    "Только для администратора. Укажите код точки, например PT-0001. Партнёру"
                            + " оставить пустым.")
    public Object kits() {
        return service.kits();
    }

    @PostMapping("/api/partner/issue")
    @Operation(
            summary = "Выдать по одноразовому коду",
            tags = {"04 · Партнёр"})
    @Parameter(
            name = "X-Point-Code",
            in = io.swagger.v3.oas.annotations.enums.ParameterIn.HEADER,
            description =
                    "Только для администратора. Укажите код точки, например PT-0001. Партнёру"
                            + " оставить пустым.")
    public Object issue(@RequestBody Issue input) {
        return service.issue(input);
    }

    @PostMapping("/api/partner/return")
    @Operation(
            summary = "Принять возврат из любой точки сети",
            tags = {"04 · Партнёр"})
    @Parameter(
            name = "X-Point-Code",
            in = io.swagger.v3.oas.annotations.enums.ParameterIn.HEADER,
            description =
                    "Только для администратора. Укажите код точки, например PT-0001. Партнёру"
                            + " оставить пустым.")
    public Object accept(@RequestBody ReturnKit input) {
        return service.accept(input);
    }

    @PostMapping("/api/partner/kits/{code}/sanitation")
    @Operation(
            summary = "Зафиксировать обработку или повреждение",
            tags = {"04 · Партнёр"})
    @Parameter(
            name = "X-Point-Code",
            in = io.swagger.v3.oas.annotations.enums.ParameterIn.HEADER,
            description =
                    "Только для администратора. Укажите код точки, например PT-0001. Партнёру"
                            + " оставить пустым.")
    public Object sanitize(@PathVariable String code, @RequestBody Cleaning input) {
        return service.sanitize(code, input);
    }

    @GetMapping("/api/partner/rentals")
    @Operation(
            summary = "История выдач и возвратов точки",
            tags = {"04 · Партнёр"})
    @Parameter(
            name = "X-Point-Code",
            in = io.swagger.v3.oas.annotations.enums.ParameterIn.HEADER,
            description =
                    "Только для администратора. Укажите код точки, например PT-0001. Партнёру"
                            + " оставить пустым.")
    public Object summary() {
        return service.summary();
    }
}
