package ru.dobryaki.dymsher.point;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Публичный список точек выдачи с числом готовых наборов (действие без входа, PROJECT.md, раздел 3). */
@RestController
@RequestMapping("/api/points")
@Tag(name = "Public catalog", description = "Points and tariffs available without signing in")
public class PointController {

    private final PointService points;

    public PointController(PointService points) {
        this.points = points;
    }

    @GetMapping
    @Operation(summary = "List public pickup points",
            description = "Returns pickup points with ready kit counts. The current implementation supplies example values.")
    public List<PointView> list() {
        return points.list();
    }
}
