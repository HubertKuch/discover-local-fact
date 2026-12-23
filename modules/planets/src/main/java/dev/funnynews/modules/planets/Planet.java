package dev.funnynews.modules.planets;

import io.github.cosinekitty.astronomy.Aberration;
import io.github.cosinekitty.astronomy.Astronomy;
import io.github.cosinekitty.astronomy.Body;
import io.github.cosinekitty.astronomy.EquatorEpoch;
import io.github.cosinekitty.astronomy.Observer;
import io.github.cosinekitty.astronomy.Refraction;
import io.github.cosinekitty.astronomy.Time;
import java.time.Instant;

/** Planets visible to the naked eye and their place in the sky. */
enum Planet {

    MERCURY(Body.Mercury),
    VENUS(Body.Venus),
    MARS(Body.Mars),
    JUPITER(Body.Jupiter),
    SATURN(Body.Saturn);

    /** Height above the horizon and direction clockwise from the north, in degrees. */
    record Position(double altitude, double azimuth) {}

    private final Body body;

    Planet(Body body) {
        this.body = body;
    }

    Position positionAt(Instant instant, double latitude, double longitude) {
        var time = Time.fromMillisecondsSince1970(instant.toEpochMilli());
        var observer = new Observer(latitude, longitude, 0);
        var place = Astronomy.equator(body, time, observer, EquatorEpoch.OfDate, Aberration.Corrected);
        var sky = Astronomy.horizon(time, observer, place.getRa(), place.getDec(), Refraction.None);
        return new Position(sky.getAltitude(), sky.getAzimuth());
    }
}
