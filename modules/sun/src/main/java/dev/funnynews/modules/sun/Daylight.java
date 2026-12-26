package dev.funnynews.modules.sun;

import dev.funnynews.fact.Area;
import io.github.cosinekitty.astronomy.Aberration;
import io.github.cosinekitty.astronomy.Astronomy;
import io.github.cosinekitty.astronomy.Body;
import io.github.cosinekitty.astronomy.Direction;
import io.github.cosinekitty.astronomy.EquatorEpoch;
import io.github.cosinekitty.astronomy.Observer;
import io.github.cosinekitty.astronomy.Refraction;
import io.github.cosinekitty.astronomy.Time;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * The Sun seen from the middle of an area, day by day in the local time zone.
 *
 * <p>Works only where the Sun rises and sets every day, so not in the polar regions.
 */
final class Daylight {

    private static final double NOON = 0;
    private static final double MIDNIGHT = 12;

    private final Observer observer;
    private final ZoneId zone;

    Daylight(Area.Box area, ZoneId zone) {
        this.observer = new Observer((area.south() + area.north()) / 2, (area.west() + area.east()) / 2, 0);
        this.zone = zone;
    }

    Instant sunrise(LocalDate date) {
        return next(Direction.Rise, date.atStartOfDay(zone).toInstant());
    }

    /** From sunrise to sunset. */
    Duration length(LocalDate date) {
        var sunrise = sunrise(date);
        return Duration.between(sunrise, next(Direction.Set, sunrise));
    }

    /** The highest the Sun gets on this day, in degrees above the horizon. */
    double noonAltitude(LocalDate date) {
        return altitude(NOON, date.atStartOfDay(zone).toInstant());
    }

    /** The lowest the Sun gets in the night that starts on this day, in degrees, negative below the horizon. */
    double midnightAltitude(LocalDate date) {
        return altitude(MIDNIGHT, date.atTime(12, 0).atZone(zone).toInstant());
    }

    private Instant next(Direction direction, Instant after) {
        var found = Astronomy.searchRiseSet(Body.Sun, observer, direction, time(after), 1.5, 0);
        return Instant.ofEpochMilli(found.toMillisecondsSince1970());
    }

    /** @param hourAngle hours since the Sun was highest in the sky */
    private double altitude(double hourAngle, Instant after) {
        var time = Astronomy.searchHourAngle(Body.Sun, observer, hourAngle, time(after), 1).getTime();
        var place = Astronomy.equator(Body.Sun, time, observer, EquatorEpoch.OfDate, Aberration.Corrected);
        return Astronomy.horizon(time, observer, place.getRa(), place.getDec(), Refraction.None).getAltitude();
    }

    private static Time time(Instant instant) {
        return Time.fromMillisecondsSince1970(instant.toEpochMilli());
    }
}
