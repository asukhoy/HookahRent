package ru.dobryaki.dymsher;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;

import org.springframework.web.bind.annotation.*;

import ru.dobryaki.dymsher.Catalog.*;
import ru.dobryaki.dymsher.admin.catalog.*;

@RestController
class CatalogController {
    private final Catalog service;

    CatalogController(Catalog service) {
        this.service = service;
    }

    @GetMapping("/api/points")
    @SecurityRequirements
    @Operation(
            summary = "Точки и число готовых наборов",
            tags = {"01 · Общий доступ"})
    public Object points() {
        return service.points();
    }

    @GetMapping("/api/tariffs")
    @SecurityRequirements
    @Operation(
            summary = "Активные тарифы",
            tags = {"01 · Общий доступ"})
    public Object tariffs() {
        return service.tariffs();
    }

    @GetMapping("/api/admin/audit-events")
    @Operation(
            summary = "Аудит изменений",
            tags = {"05 · Администратор"})
    public Object log() {
        return service.log();
    }

    @GetMapping("/api/admin/accounts")
    @Operation(
            summary = "Учётные записи",
            tags = {"05 · Администратор"})
    public Object users() {
        return service.users();
    }

    @GetMapping("/api/admin/accounts/{id}")
    @Operation(
            summary = "Карточка пользователя",
            tags = {"05 · Администратор"})
    public Object user(@PathVariable long id) {
        return service.user(id);
    }

    @PostMapping("/api/admin/accounts/{id}/{operation:block|unblock}")
    @Operation(
            summary = "Заблокировать или разблокировать",
            tags = {"05 · Администратор"})
    public Object block(
            @PathVariable long id,
            @Parameter(schema = @Schema(allowableValues = {"block", "unblock"})) @PathVariable
                    String operation,
            @RequestBody Reason body) {
        return service.block(id, operation, body);
    }

    @PostMapping("/api/admin/accounts/{id}/debt/clear")
    @Operation(
            summary = "Подтвердить погашение долга",
            tags = {"05 · Администратор"})
    public Object clear(@PathVariable long id, @RequestBody Reason body) {
        return service.clear(id, body);
    }

    @PostMapping("/api/admin/partners")
    @Operation(
            summary = "Создать партнёра",
            tags = {"05 · Администратор"})
    public Object partner(@RequestBody Partner p) {
        return service.partner(p);
    }

    @PutMapping("/api/admin/partners/{id}/point")
    @Operation(
            summary = "Переназначить точку партнёра",
            tags = {"05 · Администратор"})
    public Object assign(@PathVariable long id, @RequestBody Assignment a) {
        return service.assign(id, a);
    }

    @GetMapping("/api/admin/{group:points|kits|tariffs}")
    @Operation(
            summary = "Открыть каталог",
            tags = {"05 · Администратор"})
    public Object all(
            @Parameter(schema = @Schema(allowableValues = {"points", "kits", "tariffs"}))
                    @PathVariable
                    String group) {
        return service.all(group);
    }

    @GetMapping("/api/admin/{group:points|kits|tariffs}/{code}")
    @Operation(
            summary = "Найти запись по коду",
            tags = {"05 · Администратор"})
    public Object item(
            @Parameter(schema = @Schema(allowableValues = {"points", "kits", "tariffs"}))
                    @PathVariable
                    String group,
            @PathVariable String code) {
        return service.item(group, code);
    }

    @PostMapping("/api/admin/points")
    @Operation(
            summary = "Добавить точку",
            tags = {"05 · Администратор"})
    public Object create(@RequestBody CreatePointRequest p) {
        return service.create(p);
    }

    @PutMapping("/api/admin/points/{code}")
    @Operation(
            summary = "Изменить точку",
            tags = {"05 · Администратор"})
    public Object change(@PathVariable String code, @RequestBody UpdatePointRequest p) {
        return service.change(code, p);
    }

    @PostMapping("/api/admin/kits")
    @Operation(
            summary = "Принять новый набор на обработку",
            tags = {"05 · Администратор"})
    public Object create(@RequestBody NewKit k) {
        return service.create(k);
    }

    @PutMapping("/api/admin/kits/{code}")
    @Operation(
            summary = "Отправить в ремонт или на обработку",
            tags = {"05 · Администратор"})
    public Object change(@PathVariable String code, @RequestBody ChangeKit k) {
        return service.change(code, k);
    }

    @PostMapping("/api/admin/tariffs")
    @Operation(
            summary = "Создать тариф",
            tags = {"05 · Администратор"})
    public Object create(@RequestBody CreateTariffRequest t) {
        return service.create(t);
    }

    @PutMapping("/api/admin/tariffs/{code}")
    @Operation(
            summary = "Изменить тариф для новых броней",
            tags = {"05 · Администратор"})
    public Object change(@PathVariable String code, @RequestBody UpdateTariffRequest t) {
        return service.change(code, t);
    }

    @DeleteMapping("/api/admin/{group:points|kits|tariffs}/{code}")
    @Operation(
            summary = "Удалить неиспользуемую запись",
            tags = {"05 · Администратор"})
    public Object remove(
            @Parameter(schema = @Schema(allowableValues = {"points", "kits", "tariffs"}))
                    @PathVariable
                    String group,
            @PathVariable String code,
            @RequestBody Reason body) {
        return service.remove(group, code, body);
    }
}
