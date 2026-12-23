package dev.funnynews.modules.satellites;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.funnynews.fact.Area;
import dev.funnynews.fact.Fact;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Uses real orbits from 2026-12-23. Expected passes over Warsaw were computed independently with Skyfield. */
class SatellitesModuleTest {

    private static final Instant NOW = Instant.parse("2026-12-23T12:00:00Z");
    private static List<Fact> facts;

    @BeforeAll
    static void collect() throws IOException {
        facts = new SatellitesModule().collect(Orbits.parse(orbits()), NOW);
    }

    @Test
    void findsTheSamePassesOfTheIssAsSkyfield() {
        var iss = warsaw("25544-");

        assertEquals(3, iss.size());
        assertNear("2026-12-24T04:08:29Z", iss.get(0));
        assertNear("2026-12-24T05:41:09Z", iss.get(1));
        assertNear("2026-12-25T04:54:49Z", iss.get(2));
    }

    @Test
    void tellsWhereToLook() {
        var text = warsaw("25544-").get(1).text();

        assertTrue(text.get("pl").startsWith("Czy wiesz, że o 06:4"), text.get("pl"));
        assertTrue(text.get("pl").contains("Pojawi się na zachodzie, przeleci w połowie wysokości nieba i zniknie po 6 minutach na południowym wschodzie."), text.get("pl"));
        assertTrue(text.get("en").contains("appears in the west"), text.get("en"));
        assertTrue(text.get("en").contains("disappears after 6 minutes in the southeast"), text.get("en"));
    }

    @Test
    void showsOnlyTheBestRocketOfEachNight() {
        var rockets = warsaw("").stream().filter(fact -> !fact.externalId().startsWith("25544-")).toList();

        assertEquals(List.of("17590", "17590"), rockets.stream().map(fact -> fact.externalId().split("-")[0]).toList());
        assertNear("2026-12-24T04:17:09Z", rockets.getFirst());
        assertTrue(rockets.getFirst().text().get("pl").contains("wystrzelonej w 1987 roku"));
    }

    @Test
    void cellsCoverPolishCitiesExactlyOnce() {
        double[][] cities = {{52.2, 21.0}, {50.1, 19.9}, {54.4, 18.6}, {53.4, 14.6}, {49.3, 20.0}, {50.0, 22.0}, {54.1, 22.9}, {51.1, 17.0}, {49.8, 22.8}, {54.6, 18.8}, {51.0, 15.0}};
        for (var city : cities) {
            assertEquals(1, Poland.cells().stream().filter(cell -> covers(cell, city[0], city[1])).count(), city[0] + "," + city[1]);
        }
    }

    @Test
    void everyFactHasBothLanguagesAndUniqueId() {
        var ids = new HashSet<String>();
        for (var fact : facts) {
            assertTrue(ids.add(fact.externalId()));
            assertEquals(2, fact.text().size());
            fact.text().values().forEach(text -> assertFalse(text.contains("{"), text));
        }
    }

    @Test
    void rejectsPageThatIsNotTheList() {
        assertThrows(IOException.class, () -> Orbits.parse("GP data has not updated since your last successful download"));
    }

    private static List<Fact> warsaw(String idPrefix) {
        return facts.stream()
                .filter(fact -> covers((Area.Box) fact.area(), 52.2, 21.0))
                .filter(fact -> fact.externalId().startsWith(idPrefix))
                .sorted(Comparator.comparing(Fact::validTo))
                .toList();
    }

    private static boolean covers(Area.Box cell, double latitude, double longitude) {
        return cell.south() <= latitude && latitude <= cell.north() && cell.west() <= longitude && longitude <= cell.east();
    }

    /** The middle of a cell is up to 40 km away from Warsaw, which shifts a pass by several seconds. */
    private static void assertNear(String expectedStart, Fact fact) {
        var start = fact.validFrom().plus(Duration.ofHours(12));
        var difference = Duration.between(Instant.parse(expectedStart), start).abs();
        assertTrue(difference.compareTo(Duration.ofSeconds(45)) <= 0, expectedStart + " but was " + start);
    }

    private static String orbits() throws IOException {
        try (var stream = SatellitesModuleTest.class.getResourceAsStream("visual.tle")) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
