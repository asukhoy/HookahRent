package ru.dobryaki.dymsher.point;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Публичный список точек выдачи с числом готовых наборов (действие без входа, PROJECT.md, раздел 3). */
@RestController
@RequestMapping("/api/points")
public class PointController {

    private static final String LIST_POINTS = """
            SELECT p.code, p.name, p.address,
                   COUNT(k.id) FILTER (WHERE k.status = 'READY') AS ready_kits
            FROM point p
            LEFT JOIN kit k ON k.point_id = p.id
            WHERE p.active
            GROUP BY p.id, p.code, p.name, p.address
            ORDER BY p.code
            """;

    private final JdbcTemplate jdbc;

    public PointController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public List<PointView> list() {
        return jdbc.query(LIST_POINTS, (rs, rowNum) -> new PointView(
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("address"),
                rs.getLong("ready_kits")));
    }
}
