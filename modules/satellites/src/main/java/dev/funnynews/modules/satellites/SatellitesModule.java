package dev.funnynews.modules.satellites;

import dev.funnynews.fact.Area;
import dev.funnynews.fact.Fact;
import dev.funnynews.module.Compass;
import dev.funnynews.module.FactModule;
import dev.funnynews.module.Messages;
import dev.funnynews.module.Poland;
import dev.funnynews.modules.satellites.Orbits.Kind;
import dev.funnynews.modules.satellites.Orbits.Satellite;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Tells when and where to look to see the International Space Station or a piece of an old rocket. */
@ApplicationScoped
class SatellitesModule implements FactModule {

    private static final Duration AHEAD = Duration.ofHours(48);
    private static final Duration ANNOUNCED_BEFORE = Duration.ofHours(12);
    private static final Duration HALF_DAY = Duration.ofHours(12);

    private final Messages messages = new Messages(SatellitesModule.class);

    private record Sighting(Satellite satellite, Area.Box cell, Pass pass) {}

    private record CellAndNight(Area.Box cell, LocalDate night) {}

    @Override
    public String name() {
        return "satellites";
    }

    @Override
    public Duration interval() {
        return Duration.ofHours(12);
    }

    @Override
    public Collection<Fact> collect() throws Exception {
        return collect(Orbits.download(), Instant.now());
    }

    List<Fact> collect(List<Satellite> satellites, Instant now) {
        var finder = new PassFinder(Poland.cells());
        var facts = new HashMap<String, Fact>();
        var bestRockets = new HashMap<CellAndNight, Sighting>();
        for (var satellite : satellites) {
            boolean iss = satellite.kind() == Kind.ISS;
            // A rocket is much dimmer than the ISS: it needs a darker sky and has to fly almost overhead.
            var passes = finder.find(satellite.orbit(), now, now.plus(AHEAD), iss ? -6 : -10);
            passes.forEach((cell, found) -> found.stream()
                    .filter(pass -> pass.maxElevation() >= (iss ? 30 : 60))
                    .map(pass -> new Sighting(satellite, cell, pass))
                    .forEach(sighting -> {
                        if (iss) {
                            add(facts, sighting);
                        } else {
                            bestRockets.merge(new CellAndNight(cell, night(sighting.pass())), sighting, SatellitesModule::higher);
                        }
                    }));
        }
        bestRockets.values().forEach(sighting -> add(facts, sighting));
        return List.copyOf(facts.values());
    }

    private void add(Map<String, Fact> facts, Sighting sighting) {
        var fact = fact(sighting);
        facts.put(fact.externalId(), fact);
    }

    /** From noon to noon, so that an evening and the following morning are one night. */
    private static LocalDate night(Pass pass) {
        return LocalDate.ofInstant(pass.start().minus(HALF_DAY), Poland.ZONE);
    }

    private static Sighting higher(Sighting one, Sighting other) {
        return Comparator.<Sighting>comparingDouble(sighting -> sighting.pass().maxElevation())
                .compare(one, other) >= 0 ? one : other;
    }

    private Fact fact(Sighting sighting) {
        var pass = sighting.pass();
        var satellite = sighting.satellite();
        boolean iss = satellite.kind() == Kind.ISS;
        var text = messages.render(iss ? "iss" : "zenit-rocket", Map.of(
                "time", pass.start().atZone(Poland.ZONE),
                "from", Compass.direction(pass.startAzimuth()),
                "to", Compass.direction(pass.endAzimuth()),
                "minutes", pass.minutes(),
                "year", String.valueOf(satellite.launchYear()),
                "height", pass.maxElevation() >= 70 ? "overhead" : pass.maxElevation() >= 45 ? "high" : "medium"));
        var cell = sighting.cell();
        return new Fact(
                "%d-%s-%s-%d".formatted(satellite.orbit().getCatnum(), cell.south(), cell.west(), pass.start().getEpochSecond() / 600),
                text,
                "CelesTrak",
                cell,
                pass.start().minus(ANNOUNCED_BEFORE),
                pass.end(),
                (int) Math.round(pass.maxElevation() / 3) + (iss ? 68 : 45));
    }
}
