package dev.funnynews.modules.skyevents;

import dev.funnynews.fact.Fact;
import dev.funnynews.module.Messages;
import io.github.cosinekitty.astronomy.Aberration;
import io.github.cosinekitty.astronomy.Astronomy;
import io.github.cosinekitty.astronomy.Body;
import io.github.cosinekitty.astronomy.Time;
import io.github.cosinekitty.astronomy.Vector;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/** Finds planets that appear close to the Moon or to each other. They look the same from everywhere on Earth. */
final class Meetings {

    /** Until 2050 the longest time without any meeting is 63 days, and a module has to find something. */
    private static final int HOURS_AHEAD = 90 * 24;

    private static final List<Body> PLANETS = List.of(Body.Mercury, Body.Venus, Body.Mars, Body.Jupiter, Body.Saturn);
    private static final double CLOSE_TO_MOON = 5;
    private static final double CLOSE_TO_PLANET = 2;

    /** Closer to the Sun, a planet drowns in daylight. In degrees. */
    private static final double MIN_FROM_SUN = 15;

    private final Messages messages;

    Meetings(Messages messages) {
        this.messages = messages;
    }

    List<Fact> find(Instant now) {
        var start = now.truncatedTo(ChronoUnit.HOURS);
        var sky = IntStream.range(0, HOURS_AHEAD).mapToObj(hour -> sky(start.plus(Duration.ofHours(hour)))).toList();
        var facts = new ArrayList<Fact>();
        for (int i = 0; i < PLANETS.size(); i++) {
            find(facts, start, sky, Body.Moon, PLANETS.get(i), CLOSE_TO_MOON);
            for (int j = i + 1; j < PLANETS.size(); j++) {
                find(facts, start, sky, PLANETS.get(i), PLANETS.get(j), CLOSE_TO_PLANET);
            }
        }
        return facts;
    }

    /** Directions to the Moon and to the planets that are not lost in the glare of the Sun. */
    private static Map<Body, Vector> sky(Instant instant) {
        var time = Time.fromMillisecondsSince1970(instant.toEpochMilli());
        var sun = Astronomy.geoVector(Body.Sun, time, Aberration.Corrected);
        var sky = new EnumMap<Body, Vector>(Body.class);
        sky.put(Body.Moon, Astronomy.geoVector(Body.Moon, time, Aberration.Corrected));
        for (var planet : PLANETS) {
            var direction = Astronomy.geoVector(planet, time, Aberration.Corrected);
            if (direction.angleWith(sun) > MIN_FROM_SUN) {
                sky.put(planet, direction);
            }
        }
        return sky;
    }

    private void find(List<Fact> facts, Instant start, List<Map<Body, Vector>> sky, Body one, Body other, double limit) {
        Instant from = null;
        for (int hour = 0; hour <= sky.size(); hour++) {
            var time = start.plus(Duration.ofHours(hour));
            boolean close = hour < sky.size() && isClose(sky.get(hour).get(one), sky.get(hour).get(other), limit);
            if (close && from == null) {
                from = time;
            } else if (!close && from != null) {
                facts.add(fact(one, other, from, time));
                from = null;
            }
        }
    }

    private static boolean isClose(Vector one, Vector other, double limit) {
        return one != null && other != null && one.angleWith(other) < limit;
    }

    private Fact fact(Body one, Body other, Instant from, Instant to) {
        boolean moon = one == Body.Moon;
        return new Fact(
                "%s-%s-%s".formatted(one, other, LocalDate.ofInstant(to, ZoneOffset.UTC)),
                messages.render(moon ? "moon-and-planet" : "two-planets", Map.of("one", one.name(), "other", other.name())),
                "Astronomy Engine",
                null,
                from,
                to,
                moon ? 80 : 88);
    }
}
