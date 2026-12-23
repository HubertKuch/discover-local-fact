package dev.funnynews.modules.skyevents;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.funnynews.fact.Area;
import dev.funnynews.fact.Fact;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Times and visibility of real events were computed independently with Skyfield. */
class SkyEventsModuleTest {

    private static final double[] WARSAW = {52.2, 21.0};
    private static final double[] TAIPEI = {25.0, 121.5};
    private static final double[] NEW_YORK = {40.7, -74.0};

    private final SkyEventsModule module = new SkyEventsModule();

    @Test
    void announcesPartialSolarEclipseOf2027InWarsawButNotInTaipei() {
        var facts = module.collect(Instant.parse("2027-07-30T12:00:00Z"));

        assertEquals(0, find(facts, "solar-eclipse", TAIPEI, "2027-08-02T09:24:00Z").size());
        var now = only(find(facts, "solar-eclipse", WARSAW, "2027-08-02T09:24:00Z"));
        assertTrue(now.text().get("pl").contains("właśnie teraz Księżyc zasłania Słońce nad Twoją okolicą, maksymalnie w około 30%"), now.text().get("pl"));
        assertNear("2027-08-02T08:29:00Z", now.validFrom());
        assertNear("2027-08-02T10:20:00Z", now.validTo());
        assertTrue(only(find(facts, "solar-eclipse", WARSAW, "2027-07-30T12:00:00Z")).text().get("pl").contains("za około 3 dni"));
    }

    @Test
    void solarEclipseAlwaysWarnsAboutTheEyes() {
        module.collect(Instant.parse("2027-07-30T12:00:00Z")).stream()
                .filter(fact -> fact.externalId().startsWith("solar"))
                .forEach(fact -> {
                    assertTrue(fact.text().get("en").contains("Never look at the Sun"));
                    assertTrue(fact.text().get("pl").contains("Nigdy nie patrz na Słońce"));
                });
    }

    @Test
    void announcesTotalLunarEclipseOnlyWhereTheMoonIsUp() {
        var facts = module.collect(Instant.parse("2028-12-31T08:00:00Z"));
        var peak = "2028-12-31T16:52:05Z";

        assertEquals("Czy wiesz, że właśnie teraz widać stąd całkowite zaćmienie Księżyca? Księżyc robi się wtedy "
                + "miedzianoczerwony. Nie trzeba sprzętu, wystarczy czyste niebo.",
                only(find(facts, "lunar-eclipse", WARSAW, peak)).text().get("pl"));
        assertEquals(1, find(facts, "lunar-eclipse", TAIPEI, peak).size());
        assertEquals(0, find(facts, "lunar-eclipse", NEW_YORK, peak).size());
    }

    @Test
    void ignoresPenumbralEclipse() {
        var facts = module.collect(Instant.parse("2027-02-20T12:00:00Z"));

        assertTrue(facts.stream().noneMatch(fact -> fact.externalId().startsWith("lunar-eclipse")));
    }

    @Test
    void showsJupiterNextToTheMoonEverywhere() {
        var facts = module.collect(Instant.parse("2026-12-23T12:00:00Z"));
        var meeting = facts.stream().filter(fact -> fact.externalId().startsWith("Moon-Jupiter")).findFirst().orElseThrow();

        assertNull(meeting.area());
        assertNear("2026-12-27T09:00:00Z", meeting.validFrom());
        assertEquals("Czy wiesz, że jasny punkt, który jest teraz tuż obok Księżyca, to nie gwiazda, tylko Jowisz? "
                + "Zobaczysz to w nocy, gdy Księżyc jest nad horyzontem.", meeting.text().get("pl"));
    }

    @Test
    void stagesFollowEachOtherWithoutGaps() {
        var start = Instant.parse("2027-08-02T08:29:00Z");
        var stages = Countdown.to(start, start.plus(Duration.ofHours(2)));

        for (int i = 1; i < stages.size(); i++) {
            assertEquals(stages.get(i - 1).to(), stages.get(i).from());
        }
        assertEquals(start.plus(Duration.ofHours(2)), stages.getLast().to());
    }

    /** Over two years, split into parts that run at the same time. */
    @ParameterizedTest
    @ValueSource(ints = {0, 22, 44, 66, 88})
    void alwaysFindsSomethingAndFillsAllTexts(int firstWeek) {
        for (int week = firstWeek; week < firstWeek + 22; week++) {
            var facts = module.collect(Instant.parse("2026-12-23T12:00:00Z").plus(Duration.ofDays(7L * week)));
            var ids = new HashSet<String>();
            assertFalse(facts.isEmpty());
            for (var fact : facts) {
                assertTrue(ids.add(fact.externalId()), fact.externalId());
                fact.text().values().forEach(text -> assertFalse(text.contains("{") || text.contains("''"), text));
            }
        }
    }

    private static List<Fact> find(List<Fact> facts, String type, double[] place, String time) {
        var moment = Instant.parse(time);
        return facts.stream()
                .filter(fact -> fact.externalId().startsWith(type))
                .filter(fact -> !moment.isBefore(fact.validFrom()) && moment.isBefore(fact.validTo()))
                .filter(fact -> fact.area() instanceof Area.Box cell
                        && cell.south() <= place[0] && place[0] <= cell.north() && cell.west() <= place[1] && place[1] <= cell.east())
                .toList();
    }

    private static Fact only(List<Fact> facts) {
        assertEquals(1, facts.size());
        return facts.getFirst();
    }

    private static void assertNear(String expected, Instant actual) {
        assertTrue(Duration.between(Instant.parse(expected), actual).abs().toMinutes() <= 5, expected + " but was " + actual);
    }
}
