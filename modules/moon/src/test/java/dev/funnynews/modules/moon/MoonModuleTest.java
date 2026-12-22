package dev.funnynews.modules.moon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.funnynews.fact.Fact;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The supermoon of 2026-12-24 is at about 01:30 UTC. */
class MoonModuleTest {

    private static final Instant NOW = Instant.parse("2026-12-22T19:00:00Z");

    private final MoonModule module = new MoonModule();

    @ParameterizedTest
    @CsvSource({
        "2026-12-22T12:00:00Z, za około 2 dni będzie superpełnia, in about 2 days",
        "2026-12-23T00:00:00Z, mniej więcej za dobę będzie superpełnia, in about a day",
        "2026-12-23T18:00:00Z, właśnie jest superpełnia, right now",
        "2026-12-24T12:00:00Z, właśnie jest superpełnia, right now"
    })
    void countsDownToTheSupermoon(Instant time, String polish, String english) {
        var text = fullMoonAt(time).getFirst().text();
        assertTrue(text.get("pl").contains(polish), text.get("pl"));
        assertTrue(text.get("en").contains(english), text.get("en"));
    }

    @Test
    void neverShowsTwoCountdownsToTheSamePhaseAtOnce() {
        for (int hour = 0; hour < 48; hour++) {
            assertEquals(1, fullMoonAt(NOW.minus(Duration.ofDays(1)).plus(Duration.ofHours(hour))).size());
        }
        assertEquals(0, fullMoonAt(Instant.parse("2026-12-24T14:00:00Z")).size());
    }

    @Test
    void isTheSameEverywhereInTheWorld() {
        module.collect(NOW).forEach(fact -> assertNull(fact.area()));
    }

    @Test
    void repeatedRunGivesTheSameFacts() {
        assertEquals(module.collect(NOW), module.collect(NOW.plus(Duration.ofHours(3))));
    }

    @Test
    void worksOnEveryDayOfTheYearInBothLanguages() {
        for (int day = 0; day < 366; day++) {
            var facts = module.collect(NOW.plus(Duration.ofDays(day)));
            assertEquals(12, facts.stream().map(Fact::externalId).distinct().count());
            for (var fact : facts) {
                assertEquals(2, fact.text().size());
                fact.text().values().forEach(text -> assertFalse(text.contains("{"), text));
            }
        }
    }

    private List<Fact> fullMoonAt(Instant time) {
        return module.collect(NOW).stream()
                .filter(fact -> fact.externalId().startsWith("full-moon"))
                .filter(fact -> !time.isBefore(fact.validFrom()) && time.isBefore(fact.validTo()))
                .toList();
    }
}
