package dev.funnynews.api;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

import dev.funnynews.fact.Area;
import dev.funnynews.fact.Fact;
import dev.funnynews.fact.FactStore;
import io.agroal.api.AgroalDataSource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.ValidatableResponse;
import jakarta.inject.Inject;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

@QuarkusTest
class FactsApiTest {

    private static final Area WARSAW = new Area.Circle(52.23, 21.01, 15_000);
    private static final Area KRAKOW = new Area.Circle(50.06, 19.94, 15_000);
    private static final Instant NOW = Instant.now();

    @Inject
    FactStore store;

    @Inject
    AgroalDataSource dataSource;

    @AfterEach
    void clear() throws SQLException {
        execute("TRUNCATE fact");
    }

    @Test
    void returnsLocalAndGlobalFactsFromTheMostInteresting() throws SQLException {
        store.replace("a", List.of(
                fact("Warsaw", WARSAW, Duration.ZERO, 40), fact("Krakow", KRAKOW, Duration.ZERO, 99),
                fact("Everywhere", null, Duration.ZERO, 60)));

        warsaw("en").body("facts.text", contains("Everywhere", "Warsaw"));
    }

    @Test
    void returnsOnlyFactsValidWithinTheNextDay() throws SQLException {
        store.replace("a", List.of(
                fact("Soon", WARSAW, Duration.ofHours(23), 50), fact("Too late", WARSAW, Duration.ofHours(25), 50)));
        execute("""
                INSERT INTO fact (module, external_id, text, attribution, validity, score)
                VALUES ('b', '1', '{"en": "Expired"}', 'Source', tstzrange(now() - interval '2 h', now() - interval '1 s'), 99)""");

        warsaw("en").body("facts.text", contains("Soon"));
    }

    @Test
    void returnsAtMostTwentyFacts() throws SQLException {
        store.replace("a", IntStream.range(0, 50)
                .mapToObj(i -> fact("Fact " + i, i % 2 == 0 ? WARSAW : null, Duration.ZERO, i)).toList());

        warsaw("en").body("facts", hasSize(20)).body("facts[0].text", equalTo("Fact 49"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            pl-PL,pl;q=0.9,en;q=0.8 | pl | Pełnia
            en-US                   | en | Full moon
            de                      | en | Full moon
            ;;;                     | en | Full moon
            """)
    void answersInTheRequestedLanguageOrEnglish(String header, String language, String text) throws SQLException {
        store.replace("a", List.of(new Fact("1", Map.of("en", "Full moon", "pl", "Pełnia"), "Source", null,
                NOW, NOW.plusSeconds(3600), 50)));

        warsaw(header).header("Content-Language", language).body("facts.text", contains(text));
    }

    @Test
    void usesEnglishTextWhenTranslationIsMissing() throws SQLException {
        store.replace("a", List.of(fact("Only English", null, Duration.ZERO, 50)));

        warsaw("pl").body("facts.text", contains("Only English"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "?lat=52", "?lon=21", "?lat=91&lon=21", "?lat=52&lon=-181", "?lat=NaN&lon=21", "?lat=x&lon=21"})
    void rejectsBadCoordinates(String query) {
        given().get("/facts" + query).then().statusCode(400).body("code", equalTo("invalid_coordinates"));
    }

    @Test
    void databaseFailureGivesStableCode() throws SQLException {
        execute("ALTER TABLE fact RENAME TO fact_hidden");
        try {
            given().get("/facts?lat=52.2&lon=21.0").then().statusCode(503).body("code", equalTo("unavailable"));
        } finally {
            execute("ALTER TABLE fact_hidden RENAME TO fact");
        }
    }

    private static ValidatableResponse warsaw(String language) {
        return given().header("Accept-Language", language).get("/facts?lat=52.2&lon=21.0").then().statusCode(200);
    }

    private static Fact fact(String text, Area area, Duration startsIn, int score) {
        var start = NOW.plus(startsIn);
        return new Fact(text, Map.of("en", text), "Source", area, start, start.plusSeconds(3600), score);
    }

    private void execute(String sql) throws SQLException {
        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
