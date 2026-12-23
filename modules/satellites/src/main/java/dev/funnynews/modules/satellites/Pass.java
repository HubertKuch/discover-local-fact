package dev.funnynews.modules.satellites;

import java.time.Duration;
import java.time.Instant;

/** The part of a flight over one place when the satellite can be seen. Angles are in degrees. */
record Pass(Instant start, Instant end, double startAzimuth, double endAzimuth, double maxElevation) {

    long minutes() {
        return Math.max(1, Math.round(Duration.between(start, end).toSeconds() / 60.0));
    }
}
