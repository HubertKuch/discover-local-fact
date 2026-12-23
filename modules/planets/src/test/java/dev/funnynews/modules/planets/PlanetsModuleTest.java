package dev.funnynews.modules.planets;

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

class PlanetsModuleTest {

    private static final Instant NOW = Instant.parse("2026-12-23T12:00:00Z");

    private final PlanetsModule module = new PlanetsModule();

    @Test
    void tellsWhereToLookFromWarsaw() {
        assertEquals("Czy wiesz, że najjaśniejszy punkt, który krótko przed wschodem Słońca widać na południowym wschodzie, "
                + "to nie gwiazda, tylko Wenus? Doba trwa tam dłużej niż rok.", text("venus", 52.2, "pl"));
        assertEquals("Did you know that the calm, yellowish point visible in the southeast shortly after sunset is not a star "
                + "but Saturn? It would float on water, if there were a big enough ocean.", text("saturn", 52.2, "en"));
    }

    @Test
    void doesNotAnnouncePlanetHiddenByTheSun() {
        assertEquals(List.of(), find("mercury", 52.2));
    }

    @Test
    void beltsCoverInhabitedLatitudesWithoutOverlap() {
        for (int tenths = -550; tenths <= 699; tenths++) {
            assertTrue(find("jupiter", tenths / 10.0).size() <= 1);
        }
        assertEquals(1, find("jupiter", 25.0).size());
        assertEquals(1, find("jupiter", -33.9).size());
    }

    @Test
    void worksAllYearIncludingPolarDayAndNight() {
        for (int day = 0; day < 366; day++) {
            var facts = module.collect(NOW.plus(Duration.ofDays(day)));
            var ids = new HashSet<String>();
            assertFalse(facts.isEmpty());
            for (var fact : facts) {
                assertTrue(ids.add(fact.externalId()));
                fact.text().values().forEach(text -> assertFalse(text.contains("{"), text));
            }
        }
    }

    private String text(String planet, double latitude, String language) {
        return find(planet, latitude).getFirst().text().get(language);
    }

    private List<Fact> find(String planet, double latitude) {
        return module.collect(NOW).stream()
                .filter(fact -> fact.externalId().startsWith(planet))
                .filter(fact -> fact.area() instanceof Area.Box belt && belt.south() <= latitude && latitude <= belt.north())
                .toList();
    }
}
