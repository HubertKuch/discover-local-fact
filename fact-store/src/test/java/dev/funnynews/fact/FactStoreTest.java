package dev.funnynews.fact;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.agroal.api.AgroalDataSource;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.SQLException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
class FactStoreTest {

    private static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.MICROS);
    private static final Area WARSAW = new Area.Circle(52.23, 21.01, 15_000);

    @Inject
    FactStore store;

    @Inject
    AgroalDataSource dataSource;

    @BeforeEach
    void clear() throws SQLException {
        execute("TRUNCATE fact");
    }

    @Test
    void storesFactsExactlyAsGiven() throws SQLException {
        var tricky = "Zażółć \"gęślą\", jaźń\nnew line \\N 🚂";
        store.replace("a", List.of(
                fact("local", tricky, WARSAW, NOW.plusSeconds(60)), fact("global", "Text", null, NOW.plusSeconds(60))));

        assertEquals(List.of(tricky), strings("SELECT text ->> 'en' FROM fact WHERE external_id = 'local'"));
        assertEquals(List.of("local"), strings("""
                SELECT external_id FROM fact
                WHERE ST_Covers(area, ST_SetSRID(ST_MakePoint(21.1, 52.3), 4326))"""));
        assertEquals(List.of("global"), strings("SELECT external_id FROM fact WHERE area IS NULL"));
        assertEquals(List.of("0"), strings("""
                SELECT count(*) FROM fact WHERE ST_Covers(area, ST_SetSRID(ST_MakePoint(19.94, 50.06), 4326))"""));
    }

    @Test
    void placeInsideGridBelongsToOneCell() throws SQLException {
        store.replace("a", List.of(
                fact("west", "Text", new Area.Box(51.95, 20.35, 52.45, 21.05), NOW.plusSeconds(60)),
                fact("east", "Text", new Area.Box(51.95, 21.05, 52.45, 21.75), NOW.plusSeconds(60))));

        assertEquals(List.of("west"), strings("""
                SELECT external_id FROM fact
                WHERE ST_Covers(area, ST_SetSRID(ST_MakePoint(21.0, 52.2), 4326))"""));
    }

    @Test
    void repeatedReplaceDoesNotTouchUnchangedRows() throws SQLException {
        var facts = List.of(fact("1", "One", WARSAW, NOW.plusSeconds(60)), fact("2", "Two", null, NOW.plusSeconds(60)));
        assertEquals(new ReplaceResult(2, 0), store.replace("a", facts));
        var before = strings("SELECT xmin || ':' || ctid FROM fact ORDER BY id");

        assertEquals(new ReplaceResult(0, 0), store.replace("a", facts));

        assertEquals(before, strings("SELECT xmin || ':' || ctid FROM fact ORDER BY id"));
    }

    @Test
    void updatesChangedAndDeletesMissingFactsOfOneModuleOnly() throws SQLException {
        store.replace("a", List.of(
                fact("keep", "Old", null, NOW.plusSeconds(60)), fact("drop", "Text", null, NOW.plusSeconds(60))));
        store.replace("b", List.of(fact("drop", "Other module", null, NOW.plusSeconds(60))));

        assertEquals(new ReplaceResult(1, 1), store.replace("a", List.of(fact("keep", "New", null, NOW.plusSeconds(60)))));

        assertEquals(List.of("a:keep:New", "b:drop:Other module"),
                strings("SELECT module || ':' || external_id || ':' || (text ->> 'en') FROM fact ORDER BY module"));
    }

    @Test
    void failedReplaceChangesNothing() throws SQLException {
        store.replace("a", List.of(fact("1", "Old", null, NOW.plusSeconds(60))));
        var duplicate = fact("2", "New", null, NOW.plusSeconds(60));

        assertThrows(SQLException.class, () -> store.replace("a", List.of(duplicate, duplicate)));
        assertThrows(IllegalArgumentException.class, () -> store.replace("a", List.of()));

        assertEquals(List.of("Old"), strings("SELECT text ->> 'en' FROM fact"));
        assertEquals(new ReplaceResult(1, 1), store.replace("a", List.of(duplicate)));
    }

    @Test
    void doesNotWriteExpiredFacts() throws SQLException {
        store.replace("a", List.of(
                fact("expired", "Text", null, NOW.minusSeconds(1)), fact("valid", "Text", null, NOW.plusSeconds(60))));

        assertEquals(List.of("valid"), strings("SELECT external_id FROM fact"));
    }

    @Test
    void removesStoredFactWhoseNewVersionHasExpired() throws SQLException {
        store.replace("a", List.of(fact("1", "Old", null, NOW.plusSeconds(60))));

        assertEquals(new ReplaceResult(0, 1), store.replace("a", List.of(fact("1", "New", null, NOW.minusSeconds(1)))));

        assertEquals(List.of(), strings("SELECT external_id FROM fact"));
    }

    @Test
    void deletesExpiredFactsAcrossBatchesAndKeepsValidOnes() throws SQLException {
        execute("""
                INSERT INTO fact (module, external_id, text, attribution, validity, score)
                SELECT 'gone', i::text, '{"en": "Text"}', 'Source',
                       tstzrange(now() - interval '2 hours', now() - interval '1 second'), 1
                FROM generate_series(1, 25000) i""");
        store.replace("a", List.of(fact("valid", "Text", null, NOW.plusSeconds(60))));

        assertEquals(25_000, store.deleteExpired());

        assertEquals(List.of("valid"), strings("SELECT external_id FROM fact"));
    }

    @Test
    void deletesFactsOfModulesThatAreNotListed() throws SQLException {
        store.replace("a", List.of(fact("1", "Text", null, NOW.plusSeconds(60))));
        store.replace("b", List.of(fact("1", "Text", null, NOW.plusSeconds(60))));

        assertEquals(1, store.deleteModulesExcept(Set.of("a")));
        assertEquals(List.of("a"), strings("SELECT module FROM fact"));
        assertEquals(1, store.deleteModulesExcept(Set.of()));
    }

    private static Fact fact(String id, String text, Area area, Instant validTo) {
        return new Fact(id, Map.of("en", text, "pl", text), "Source", area, NOW.minusSeconds(3600), validTo, 50);
    }

    private void execute(String sql) throws SQLException {
        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private List<String> strings(String sql) throws SQLException {
        try (var connection = dataSource.getConnection();
                var statement = connection.createStatement();
                var result = statement.executeQuery(sql)) {
            var values = new ArrayList<String>();
            while (result.next()) {
                values.add(result.getString(1));
            }
            return values;
        }
    }
}
