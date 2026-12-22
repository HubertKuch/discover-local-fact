package dev.funnynews.api;

import io.agroal.api.AgroalDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/** Finds the best facts for a place, valid within the next 24 hours. */
@ApplicationScoped
class FactQuery {

    /** Two subqueries, so local and global facts each use their own index, see ADR 0003. */
    private static final String SQL = """
            SELECT id, coalesce(text ->> ?, text ->> 'en') AS text, attribution,
                   lower(validity) AS valid_from, upper(validity) AS valid_to
            FROM (
              (SELECT * FROM fact
                WHERE ST_Covers(area, ST_SetSRID(ST_MakePoint(?, ?), 4326))
                  AND validity && tstzrange(now(), now() + interval '24 hours')
                ORDER BY score DESC, id LIMIT 20)
              UNION ALL
              (SELECT * FROM fact
                WHERE area IS NULL
                  AND validity && tstzrange(now(), now() + interval '24 hours')
                ORDER BY score DESC, id LIMIT 20)
            ) best
            ORDER BY score DESC, id
            LIMIT 20""";

    private final AgroalDataSource dataSource;

    FactQuery(AgroalDataSource dataSource) {
        this.dataSource = dataSource;
    }

    List<FactView> find(double latitude, double longitude, String language) throws SQLException {
        try (var connection = dataSource.getConnection(); var statement = connection.prepareStatement(SQL)) {
            statement.setString(1, language);
            statement.setDouble(2, longitude);
            statement.setDouble(3, latitude);
            try (var result = statement.executeQuery()) {
                var facts = new ArrayList<FactView>();
                while (result.next()) {
                    facts.add(new FactView(
                            result.getLong("id"), result.getString("text"), result.getString("attribution"),
                            instant(result, "valid_from"), instant(result, "valid_to")));
                }
                return facts;
            }
        }
    }

    private static Instant instant(ResultSet result, String column) throws SQLException {
        return result.getObject(column, OffsetDateTime.class).toInstant();
    }
}
