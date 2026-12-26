package dev.funnynews.modules.sun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.funnynews.fact.Area;
import dev.funnynews.fact.Fact;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Times of real events, and the first and last days of the seasonal facts, were computed independently with Skyfield. */
class SunModuleTest {

    private static final double WARSAW = 52.2;
    private static final double ZAKOPANE = 49.3;

    private final SunModule module = new SunModule();

    /** The solstice is at 2026-12-21 20:50 UTC, the equinox at 2027-03-20 20:25 UTC. */
    @ParameterizedTest
    @CsvSource({
        "2026-12-18T21:00:00Z, za około 3 dni będzie przesilenie grudniowe, solstice is in about 3 days",
        "2026-12-21T07:00:00Z, mniej więcej za dobę będzie przesilenie grudniowe, solstice is in about a day",
        "2026-12-22T07:00:00Z, właśnie jest przesilenie grudniowe, solstice is right now",
        "2026-12-22T09:00:00Z, za około 88 dni będzie równonoc marcowa, equinox is in about 88 days"
    })
    void countsDownOnlyToTheNearestSeason(Instant time, String polish, String english) {
        var text = only(global(time, "solstice", "equinox")).text();

        assertTrue(text.get("pl").contains(polish), text.get("pl"));
        assertTrue(text.get("en").contains(english), text.get("en"));
    }

    /** The Earth is closest to the Sun at 2027-01-03 02:33 UTC and farthest at 2027-07-05 05:06 UTC. */
    @Test
    void announcesTheDistanceToTheSunOnlyWhenItIsAboutToTurn() {
        assertTrue(only(global("2026-12-26T12:00:00Z", "perihelion")).text().get("pl")
                .startsWith("Czy wiesz, że za około 8 dni Ziemia będzie najbliżej Słońca w całym roku?"));
        assertTrue(only(global("2027-07-05T05:00:00Z", "aphelion")).text().get("pl")
                .startsWith("Czy wiesz, że właśnie teraz Ziemia jest najdalej od Słońca w całym roku?"));
        assertEquals(List.of(), global("2027-03-01T12:00:00Z", "perihelion", "aphelion"));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "2026-12-21T12:00:00Z | Czy wiesz, że dziś jest najkrótszy dzień w roku?",
        "2027-04-10T12:00:00Z | dłuższy niż w przesilenie grudniowe? Do przesilenia czerwcowego przybędzie jeszcze 3 h",
        "2027-06-21T12:00:00Z | Czy wiesz, że dziś jest najdłuższy dzień w roku?",
        "2027-10-01T12:00:00Z | krótszy niż w przesilenie czerwcowe? Do przesilenia grudniowego ubędzie jeszcze 3 h"
    })
    void comparesTheDayWithTheSolstices(Instant time, String polish) {
        var text = only(local(time, WARSAW, "day-length")).text().get("pl");

        assertTrue(text.contains(polish), text);
    }

    @ParameterizedTest
    @CsvSource({
        "2026-12-26T12:00:00Z, 'około 3,9 raza dłuższy od Ciebie', about 3.9 times as long",
        "2027-04-10T12:00:00Z, 'prawie dokładnie tyle, ile wynosi Twój wzrost', almost exactly as long",
        "2027-06-21T12:00:00Z, 'tylko około 50% Twojego wzrostu', only about 50% of your height"
    })
    void measuresTheShadow(Instant time, String polish, String english) {
        var text = only(local(time, WARSAW, "shadow")).text();

        assertTrue(text.get("pl").contains(polish), text.get("pl"));
        assertTrue(text.get("en").contains(english), text.get("en"));
    }

    @Test
    void tellsAboutLateSunrisesOnlyAfterTheDecemberSolstice() {
        assertEquals("Czy wiesz, że choć dnia już przybywa, Słońce wciąż wschodzi coraz później? "
                + "Zmieni się to dopiero około 30 grudnia.",
                only(local("2026-12-26T12:00:00Z", WARSAW, "late-sunrise")).text().get("pl"));
        assertEquals(List.of(), local("2026-12-21T12:00:00Z", WARSAW, "late-sunrise"));
        assertEquals(List.of(), local("2026-12-31T12:00:00Z", WARSAW, "late-sunrise"));
        // Sunrises get later in June too, but that has nothing to do with the days getting longer.
        assertEquals(List.of(), local("2027-06-20T12:00:00Z", WARSAW, "late-sunrise"));
    }

    @Test
    void brightNightsLastLongerInTheNorth() {
        assertEquals(List.of(), local("2027-05-15T20:00:00Z", WARSAW, "bright-night"));
        assertEquals(1, local("2027-05-25T20:00:00Z", WARSAW, "bright-night").size());
        assertEquals(List.of(), local("2027-05-25T20:00:00Z", ZAKOPANE, "bright-night"));
        assertEquals(1, local("2027-06-21T20:00:00Z", ZAKOPANE, "bright-night").size());
    }

    @Test
    void brightNightLastsUntilSunrise() {
        // 1:00 in the night in Poland, already the next day.
        assertEquals(1, local("2027-06-21T23:00:00Z", WARSAW, "bright-night").size());
        assertEquals(List.of(), local("2027-06-22T04:00:00Z", WARSAW, "bright-night"));
    }

    @Test
    void hasFactsReadyUntilTheNextRunAndADayAhead() {
        var now = Instant.parse("2027-04-10T21:59:00Z");
        var later = now.plus(Duration.ofHours(36));
        var facts = module.collect(now);

        assertEquals(1, at(facts, later, "shadow").stream().filter(fact -> covers(fact, WARSAW)).count());
        assertEquals(1, at(facts, later, "june-solstice").size());
    }

    @Test
    void worksOnEveryDayOfTheYearInBothLanguages() {
        for (int day = 0; day < 366; day++) {
            var ids = new HashSet<String>();
            for (var fact : module.collect(Instant.parse("2026-12-26T12:00:00Z").plus(Duration.ofDays(day)))) {
                assertTrue(ids.add(fact.externalId()), fact.externalId());
                assertEquals(2, fact.text().size());
                fact.text().values().forEach(text -> assertFalse(text.contains("{"), text));
            }
        }
    }

    private List<Fact> global(String time, String... types) {
        return global(Instant.parse(time), types);
    }

    private List<Fact> global(Instant time, String... types) {
        return at(module.collect(time), time, types).stream().filter(fact -> fact.area() == null).toList();
    }

    private List<Fact> local(String time, double latitude, String type) {
        return local(Instant.parse(time), latitude, type);
    }

    private List<Fact> local(Instant time, double latitude, String type) {
        return at(module.collect(time), time, type).stream().filter(fact -> covers(fact, latitude)).toList();
    }

    private static List<Fact> at(List<Fact> facts, Instant time, String... types) {
        return facts.stream()
                .filter(fact -> List.of(types).stream().anyMatch(fact.externalId()::contains))
                .filter(fact -> !time.isBefore(fact.validFrom()) && time.isBefore(fact.validTo()))
                .toList();
    }

    private static boolean covers(Fact fact, double latitude) {
        return fact.area() instanceof Area.Box belt && belt.south() <= latitude && latitude <= belt.north();
    }

    private static Fact only(List<Fact> facts) {
        assertEquals(1, facts.size());
        return facts.getFirst();
    }
}
