package dev.funnynews.modules.planets;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PlanetTest {

    /** Expected values were computed independently with Skyfield and the DE421 ephemeris. */
    @ParameterizedTest
    @CsvSource({
        "VENUS, 2026-12-23T05:00:00Z, 52.2, 21.0, 17.6, 143.4",
        "MARS, 2026-12-23T05:00:00Z, 52.2, 21.0, 43.7, 217.3",
        "JUPITER, 2026-12-23T05:00:00Z, 52.2, 21.0, 40.6, 232.7",
        "SATURN, 2026-12-23T16:00:00Z, 52.2, 21.0, 37.2, 160.8",
        "MERCURY, 2026-12-23T05:00:00Z, 52.2, 21.0, -12.0, 114.4",
        "MERCURY, 2027-06-01T12:00:00Z, -33.9, 151.2, -43.8, 273.1",
        "MARS, 2027-06-01T12:00:00Z, -33.9, 151.2, 17.1, 295.2",
        "SATURN, 2027-06-01T12:00:00Z, -33.9, 151.2, -58.6, 144.4",
        "VENUS, 2035-03-10T20:00:00Z, 1.3, 103.8, -12.1, 107.2",
        "JUPITER, 2035-03-10T20:00:00Z, 1.3, 103.8, -73.3, 63.5"
    })
    void agreesWithSkyfield(Planet planet, Instant time, double latitude, double longitude, double altitude, double azimuth) {
        var position = planet.positionAt(time, latitude, longitude);

        assertEquals(altitude, position.altitude(), 0.7);
        assertEquals(azimuth, position.azimuth(), 1.5);
    }
}
