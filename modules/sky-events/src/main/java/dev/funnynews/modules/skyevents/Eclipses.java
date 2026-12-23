package dev.funnynews.modules.skyevents;

import dev.funnynews.fact.Area;
import dev.funnynews.fact.Fact;
import dev.funnynews.module.Messages;
import io.github.cosinekitty.astronomy.Aberration;
import io.github.cosinekitty.astronomy.Astronomy;
import io.github.cosinekitty.astronomy.Body;
import io.github.cosinekitty.astronomy.EclipseKind;
import io.github.cosinekitty.astronomy.EquatorEpoch;
import io.github.cosinekitty.astronomy.Observer;
import io.github.cosinekitty.astronomy.Refraction;
import io.github.cosinekitty.astronomy.Time;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Announces eclipses, each only where it can be seen. */
final class Eclipses {

    private static final double DAYS_AHEAD = 9;

    /** An eclipse that has already started has its peak at most this long ago. */
    private static final double DAYS_BACK = 0.25;

    /** Nobody notices a smaller bite out of the Sun. */
    private static final double MIN_COVERED = 0.05;

    private final Messages messages;

    Eclipses(Messages messages) {
        this.messages = messages;
    }

    List<Fact> find(Instant now) {
        var from = Time.fromMillisecondsSince1970(now.toEpochMilli()).addDays(-DAYS_BACK);
        var to = from.addDays(DAYS_BACK + DAYS_AHEAD);
        return Stream.concat(lunar(from, to), solar(from, to)).toList();
    }

    private Stream<Fact> lunar(Time from, Time to) {
        var eclipse = Astronomy.searchLunarEclipse(from);
        // A penumbral eclipse is too faint to notice.
        if (eclipse.getPeak().compareTo(to) > 0 || eclipse.getKind() == EclipseKind.Penumbral) {
            return Stream.empty();
        }
        double halfInDays = eclipse.getSdPartial() / (24 * 60);
        var start = instant(eclipse.getPeak().addDays(-halfInDays));
        var end = instant(eclipse.getPeak().addDays(halfInDays));
        var kind = eclipse.getKind() == EclipseKind.Total ? "total" : "partial";
        return World.cells().stream()
                .filter(cell -> altitude(Body.Moon, eclipse.getPeak(), World.middle(cell)) > 0)
                .flatMap(cell -> countdown("lunar-eclipse", Map.of("kind", kind), cell, start, end));
    }

    private Stream<Fact> solar(Time from, Time to) {
        if (Astronomy.searchGlobalSolarEclipse(from).getPeak().compareTo(to) > 0) {
            return Stream.empty();
        }
        return World.cells().stream().flatMap(cell -> {
            var eclipse = Astronomy.searchLocalSolarEclipse(from, World.middle(cell));
            var peak = eclipse.getPeak();
            if (peak.getTime().compareTo(to) > 0 || peak.getAltitude() <= 0 || eclipse.getObscuration() < MIN_COVERED) {
                return Stream.empty();
            }
            // Rounded to 10, because it changes within a cell.
            long covered = Math.max(10, Math.round(eclipse.getObscuration() * 10) * 10);
            return countdown("solar-eclipse", Map.of("covered", covered), cell,
                    instant(eclipse.getPartialBegin().getTime()), instant(eclipse.getPartialEnd().getTime()));
        });
    }

    private Stream<Fact> countdown(String message, Map<String, Object> details, Area.Box cell, Instant start, Instant end) {
        var date = LocalDate.ofInstant(start, ZoneOffset.UTC);
        return Countdown.to(start, end).stream().map(stage -> {
            var arguments = new HashMap<>(details);
            arguments.put("when", stage.when());
            arguments.put("days", stage.days());
            return new Fact(
                    "%s-%s-%s-%s-%s%d".formatted(message, date, cell.south(), cell.west(), stage.when(), stage.days()),
                    messages.render(message, arguments),
                    "Astronomy Engine",
                    cell,
                    stage.from(),
                    stage.to(),
                    100 - stage.days());
        });
    }

    private static double altitude(Body body, Time time, Observer observer) {
        var place = Astronomy.equator(body, time, observer, EquatorEpoch.OfDate, Aberration.Corrected);
        return Astronomy.horizon(time, observer, place.getRa(), place.getDec(), Refraction.None).getAltitude();
    }

    private static Instant instant(Time time) {
        return Instant.ofEpochMilli(time.toMillisecondsSince1970());
    }
}
