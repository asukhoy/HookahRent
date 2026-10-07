package ru.dobryaki.dymsher.point;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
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
    @ApiResponse(responseCode = "200", description = "Fixed public catalog", content = @Content(mediaType = "application/json",
            array = @ArraySchema(schema = @Schema(implementation = PointView.class)), examples = @ExampleObject(value = """
                    [
                      {"code":"PT-0001","name":"Демо-точка А (кальянная)","address":"ул. Учебная, 1","readyKits":2},
                      {"code":"PT-0002","name":"Демо-точка Б (хостел)","address":"пр. Демонстрационный, 15","readyKits":1}
                    ]
                    """)))
    public List<PointView> list() {
        return points.list();
    }
}
