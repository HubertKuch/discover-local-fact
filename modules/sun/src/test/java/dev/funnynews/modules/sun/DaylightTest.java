package dev.funnynews.modules.sun;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.funnynews.fact.Area;
import dev.funnynews.module.Poland;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DaylightTest {

    /** Expected values were computed independently with Skyfield and the DE421 ephemeris, at longitude 19 E. */
    @ParameterizedTest
    @CsvSource({
        "52.2, 2026-12-21, 07:50:48, 462, 14.36",
        "52.2, 2027-06-21, 04:22:34, 1006, 61.24",
        "49.2, 2027-04-10, 06:03:30, 805, 48.75",
        "54.7, 2027-10-01, 06:45:33, 695, 32.11"
    })
    void agreesWithSkyfield(double latitude, LocalDate date, LocalTime sunrise, long minutes, double noonAltitude) {
        var daylight = new Daylight(new Area.Box(latitude - 0.25, 18.5, latitude + 0.25, 19.5), Poland.ZONE);

        var actualSunrise = LocalTime.ofInstant(daylight.sunrise(date), Poland.ZONE);
        assertEquals(sunrise.toSecondOfDay(), actualSunrise.toSecondOfDay(), 30);
        assertEquals(minutes, daylight.length(date).toSeconds() / 60.0, 1);
        assertEquals(noonAltitude, daylight.noonAltitude(date), 0.05);
    }
}
