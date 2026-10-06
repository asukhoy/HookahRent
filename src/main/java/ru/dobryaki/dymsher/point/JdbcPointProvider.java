package ru.dobryaki.dymsher.point;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Существующее чтение каталога из PostgreSQL в дополнительном профиле db. */
@Repository
@Profile("db")
public class JdbcPointProvider implements PointProvider {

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

    public JdbcPointProvider(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<PointView> list() {
        return jdbc.query(LIST_POINTS, (rs, rowNum) -> new PointView(
                rs.getString("code"),
                rs.getString("name"),
                rs.getString("address"),
                rs.getLong("ready_kits")));
    }
}
