package dev.funnynews.modules.planets;

import dev.funnynews.fact.Area;
import dev.funnynews.fact.Fact;
import dev.funnynews.module.Compass;
import dev.funnynews.module.FactModule;
import dev.funnynews.module.Messages;
import dev.funnynews.modules.planets.Planet.Position;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.shredzone.commons.suncalc.SunPosition;
import org.shredzone.commons.suncalc.SunTimes;

/**
 * Tells which bright "star" is really a planet and where to look for it.
 *
 * <p>Works all over the world without time zones: "shortly after sunset" the sky looks almost the same everywhere on
 * the same latitude. That is why the areas are belts around the Earth.
 */
@ApplicationScoped
class PlanetsModule implements FactModule {

    private static final double SOUTH_END = -65.05;
    private static final double NORTH_END = 69.95;
    private static final double BELT_HEIGHT = 5;

    /** The Sun has to be this far below the horizon, in degrees. */
    private static final double DARK_ENOUGH = -8;
    private static final double MIN_ALTITUDE = 10;
    private static final double OVERHEAD = 70;

    private final Messages messages = new Messages(PlanetsModule.class);

    @Override
    public String name() {
        return "planets";
    }

    @Override
    public Duration interval() {
        return Duration.ofHours(12);
    }

    @Override
    public Collection<Fact> collect() {
        return collect(Instant.now());
    }

    List<Fact> collect(Instant now) {
        var today = now.truncatedTo(ChronoUnit.DAYS);
        var facts = new ArrayList<Fact>();
        int belts = (int) Math.round((NORTH_END - SOUTH_END) / BELT_HEIGHT);
        for (int i = 0; i < belts; i++) {
            double south = Math.round((SOUTH_END + i * BELT_HEIGHT) * 100) / 100.0;
            double north = Math.round((SOUTH_END + (i + 1) * BELT_HEIGHT) * 100) / 100.0;
            var belt = new Area.Box(south, -180, north, 180);
            double latitude = (south + north) / 2;
            var darkMoments = darkMoments(today, latitude);
            for (var planet : Planet.values()) {
                addFact(facts, planet, belt, latitude, darkMoments, today);
            }
        }
        return facts;
    }

    /** At most one fact per planet: the first good moment wins, and the evening is the most convenient one. */
    private void addFact(List<Fact> facts, Planet planet, Area.Box belt, double latitude,
            Map<String, Instant> darkMoments, Instant today) {
        for (var moment : darkMoments.entrySet()) {
            var position = planet.positionAt(moment.getValue(), latitude, 0);
            if (position.altitude() >= MIN_ALTITUDE) {
                var name = planet.name().toLowerCase(Locale.ROOT);
                facts.add(new Fact(
                        name + "-" + belt.south(),
                        messages.render(name, Map.of("when", moment.getKey(), "where", where(position))),
                        "Astronomy Engine",
                        belt,
                        today,
                        today.plus(Duration.ofDays(2)),
                        score(planet)));
                return;
            }
        }
    }

    private static String where(Position position) {
        return position.altitude() >= OVERHEAD ? "overhead" : Compass.direction(position.azimuth());
    }

    /** Mercury is rarely visible at all, Venus and Jupiter are the brightest. */
    private static int score(Planet planet) {
        return switch (planet) {
            case MERCURY -> 65;
            case VENUS -> 60;
            case JUPITER -> 55;
            case MARS -> 50;
            case SATURN -> 45;
        };
    }

    /** Evening, morning and midnight at longitude 0, without those when it is not dark, as in a polar summer. */
    private static Map<String, Instant> darkMoments(Instant day, double latitude) {
        var sun = SunTimes.compute().on(day).utc().at(latitude, 0).twilight(DARK_ENOUGH).oneDay().execute();
        var moments = new LinkedHashMap<String, Instant>();
        if (sun.getSet() != null) {
            moments.put("evening", sun.getSet().toInstant());
        }
        if (sun.getRise() != null) {
            moments.put("morning", sun.getRise().toInstant());
        }
        if (sun.getNadir() != null) {
            var midnight = sun.getNadir().toInstant();
            double altitude = SunPosition.compute().on(midnight).at(latitude, 0).execute().getTrueAltitude();
            if (altitude <= DARK_ENOUGH) {
                moments.put("midnight", midnight);
            }
        }
        return moments;
    }
}
