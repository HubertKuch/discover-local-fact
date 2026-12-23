package dev.funnynews.fact;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.agroal.api.AgroalDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collection;
import java.util.Set;
import org.postgresql.PGConnection;
import org.postgresql.copy.PGCopyOutputStream;

/** The only place that writes and deletes facts. */
@ApplicationScoped
public class FactStore {

    private static final int DELETE_BATCH_SIZE = 10_000;

    private static final String CREATE_STAGING = """
            CREATE TEMP TABLE fact_staging (
              external_id text PRIMARY KEY, text jsonb, attribution text,
              shape geometry(Geometry, 4326), radius float8,
              valid_from timestamptz, valid_to timestamptz, score smallint
            ) ON COMMIT DROP""";

    private static final String DELETE_MISSING = """
            DELETE FROM fact f
            WHERE f.module = ?
              AND NOT EXISTS (
                SELECT 1 FROM fact_staging s WHERE s.external_id = f.external_id AND s.valid_to > now())""";

    private static final String UPSERT = """
            INSERT INTO fact (module, external_id, text, attribution, area, validity, score)
            SELECT ?, external_id, text, attribution,
                   CASE WHEN radius IS NULL THEN shape
                        ELSE ST_Buffer(shape::geography, radius, 'quad_segs=4')::geometry END,
                   tstzrange(valid_from, valid_to), score
            FROM fact_staging
            WHERE valid_to > now()
            ON CONFLICT (module, external_id) DO UPDATE
              SET text = EXCLUDED.text, attribution = EXCLUDED.attribution, area = EXCLUDED.area,
                  validity = EXCLUDED.validity, score = EXCLUDED.score
              WHERE (fact.text, fact.attribution, fact.area, fact.validity, fact.score)
                IS DISTINCT FROM
                    (EXCLUDED.text, EXCLUDED.attribution, EXCLUDED.area, EXCLUDED.validity, EXCLUDED.score)""";

    private static final String DELETE_EXPIRED = """
            DELETE FROM fact WHERE id IN (
              SELECT id FROM fact
              WHERE upper(validity) <= now()
              ORDER BY upper(validity)
              LIMIT ?
              FOR UPDATE SKIP LOCKED)""";

    private final AgroalDataSource dataSource;
    private final ObjectMapper json;

    FactStore(AgroalDataSource dataSource, ObjectMapper json) {
        this.dataSource = dataSource;
        this.json = json;
    }

    /**
     * Makes {@code facts} the complete set of facts of a module. Either everything changes or nothing does.
     *
     * @throws IllegalArgumentException when there are no facts, which usually means a broken source
     */
    public ReplaceResult replace(String module, Collection<Fact> facts) throws SQLException {
        if (facts.isEmpty()) {
            throw new IllegalArgumentException("Module " + module + " returned no facts");
        }
        try (var connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (var statement = connection.createStatement()) {
                    statement.execute(CREATE_STAGING);
                }
                copyToStaging(connection, facts);
                int deleted = update(connection, DELETE_MISSING, module);
                int written = update(connection, UPSERT, module);
                connection.commit();
                return new ReplaceResult(written, deleted);
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        }
    }

    /** Deletes facts of every module that is not listed. */
    public int deleteModulesExcept(Set<String> modules) throws SQLException {
        try (var connection = dataSource.getConnection();
                var statement = connection.prepareStatement("DELETE FROM fact WHERE module <> ALL (?)")) {
            statement.setArray(1, connection.createArrayOf("text", modules.toArray()));
            return statement.executeUpdate();
        }
    }

    /** Deletes expired facts in batches, each in its own transaction. */
    public int deleteExpired() throws SQLException {
        try (var connection = dataSource.getConnection();
                var statement = connection.prepareStatement(DELETE_EXPIRED)) {
            statement.setInt(1, DELETE_BATCH_SIZE);
            int total = 0;
            int deleted;
            do {
                deleted = statement.executeUpdate();
                total += deleted;
            } while (deleted > 0);
            return total;
        }
    }

    private void copyToStaging(Connection connection, Collection<Fact> facts) throws SQLException {
        var output = new PGCopyOutputStream(
                connection.unwrap(PGConnection.class), "COPY fact_staging FROM STDIN WITH (FORMAT csv)");
        try (var writer = new BufferedWriter(new OutputStreamWriter(output, StandardCharsets.UTF_8))) {
            for (var fact : facts) {
                var area = fact.area();
                writeRow(writer,
                        fact.externalId(), json.writeValueAsString(fact.text()), fact.attribution(),
                        area == null ? null : "SRID=4326;" + shape(area),
                        area instanceof Area.Circle circle ? circle.radiusMeters() : null,
                        fact.validFrom(), fact.validTo(), fact.score());
            }
        } catch (IOException e) {
            throw new SQLException("Could not copy facts", e);
        }
    }

    private static String shape(Area area) {
        return switch (area) {
            case Area.Circle c -> "POINT(" + c.longitude() + " " + c.latitude() + ")";
            case Area.Box b -> "POLYGON((%1$s %2$s, %3$s %2$s, %3$s %4$s, %1$s %4$s, %1$s %2$s))"
                    .formatted(b.west(), b.south(), b.east(), b.north());
        };
    }

    /** Every value is quoted, so an unquoted empty field can only mean NULL. */
    private static void writeRow(Writer writer, Object... values) throws IOException {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                writer.write(',');
            }
            if (values[i] != null) {
                writer.write('"');
                writer.write(values[i].toString().replace("\"", "\"\""));
                writer.write('"');
            }
        }
        writer.write('\n');
    }

    private static int update(Connection connection, String sql, String module) throws SQLException {
        try (var statement = connection.prepareStatement(sql)) {
            statement.setString(1, module);
            return statement.executeUpdate();
        }
    }
}
