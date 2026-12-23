package dev.funnynews.modules.planets;

import java.time.Duration;
import java.time.Instant;

/**
 * Planets visible to the naked eye and their place in the sky.
 *
 * <p>Uses the approximate orbits published by NASA JPL ("Approximate Positions of the Planets", valid 1800-2050).
 * They are accurate to a small fraction of a degree, far more than a compass direction needs.
 */
enum Planet {

    MERCURY(
            new double[] {0.38709927, 0.20563593, 7.00497902, 252.25032350, 77.45779628, 48.33076593},
            new double[] {0.00000037, 0.00001906, -0.00594749, 149472.67411175, 0.16047689, -0.12534081}),
    VENUS(
            new double[] {0.72333566, 0.00677672, 3.39467605, 181.97909950, 131.60246718, 76.67984255},
            new double[] {0.00000390, -0.00004107, -0.00078890, 58517.81538729, 0.00268329, -0.27769418}),
    MARS(
            new double[] {1.52371034, 0.09339410, 1.84969142, -4.55343205, -23.94362959, 49.55953891},
            new double[] {0.00001847, 0.00007882, -0.00813131, 19140.30268499, 0.44441088, -0.29257343}),
    JUPITER(
            new double[] {5.20288700, 0.04838624, 1.30439695, 34.39644051, 14.72847983, 100.47390909},
            new double[] {-0.00011607, -0.00013253, -0.00183714, 3034.74612775, 0.21252668, 0.20469106}),
    SATURN(
            new double[] {9.53667594, 0.05386179, 2.48599187, 49.95424423, 92.59887831, 113.66242448},
            new double[] {-0.00125060, -0.00050991, 0.00193609, 1222.49362201, -0.41897216, -0.28867794});

    /** Height above the horizon and direction clockwise from the north, in degrees. */
    record Position(double altitude, double azimuth) {}

    private static final double[] EARTH = {1.00000261, 0.01671123, -0.00001531, 100.46457166, 102.93768193, 0};
    private static final double[] EARTH_CHANGE = {0.00000562, -0.00004392, -0.01294668, 35999.37244981, 0.32327364, 0};

    private static final Instant J2000 = Instant.parse("2000-01-01T12:00:00Z");
    private static final double DAYS_PER_CENTURY = 36525;
    private static final double AXIAL_TILT = Math.toRadians(23.43928);

    /** Semi-major axis, eccentricity, inclination, mean longitude, longitude of perihelion, longitude of node. */
    private final double[] orbit;
    private final double[] changePerCentury;

    Planet(double[] orbit, double[] changePerCentury) {
        this.orbit = orbit;
        this.changePerCentury = changePerCentury;
    }

    Position positionAt(Instant time, double latitude, double longitude) {
        double days = Duration.between(J2000, time).toMillis() / 86_400_000.0;
        var planet = aroundSun(orbit, changePerCentury, days / DAYS_PER_CENTURY);
        var earth = aroundSun(EARTH, EARTH_CHANGE, days / DAYS_PER_CENTURY);
        double x = planet[0] - earth[0];
        double eclipticY = planet[1] - earth[1];
        double eclipticZ = planet[2] - earth[2];
        double y = eclipticY * Math.cos(AXIAL_TILT) - eclipticZ * Math.sin(AXIAL_TILT);
        double z = eclipticY * Math.sin(AXIAL_TILT) + eclipticZ * Math.cos(AXIAL_TILT);

        double rightAscension = Math.atan2(y, x);
        double declination = Math.atan2(z, Math.hypot(x, y));
        double siderealTime = Math.toRadians((280.46061837 + 360.98564736629 * days + longitude) % 360);
        return onSky(siderealTime - rightAscension, declination, Math.toRadians(latitude));
    }

    private static Position onSky(double hourAngle, double declination, double latitude) {
        double altitude = Math.asin(Math.sin(latitude) * Math.sin(declination)
                + Math.cos(latitude) * Math.cos(declination) * Math.cos(hourAngle));
        double azimuth = Math.atan2(-Math.cos(declination) * Math.sin(hourAngle),
                Math.sin(declination) * Math.cos(latitude) - Math.cos(declination) * Math.cos(hourAngle) * Math.sin(latitude));
        return new Position(Math.toDegrees(altitude), (Math.toDegrees(azimuth) + 360) % 360);
    }

    /** Position relative to the Sun in the plane of the Earth's orbit, in astronomical units. */
    private static double[] aroundSun(double[] orbit, double[] change, double centuries) {
        var now = new double[orbit.length];
        for (int i = 0; i < now.length; i++) {
            now[i] = orbit[i] + change[i] * centuries;
        }
        double axis = now[0];
        double eccentricity = now[1];
        double inclination = Math.toRadians(now[2]);
        double node = Math.toRadians(now[5]);
        double perihelion = Math.toRadians(now[4]) - node;
        double anomaly = eccentricAnomaly(Math.toRadians((now[3] - now[4]) % 360), eccentricity);

        double x = axis * (Math.cos(anomaly) - eccentricity);
        double y = axis * Math.sqrt(1 - eccentricity * eccentricity) * Math.sin(anomaly);
        double alongNode = x * Math.cos(perihelion) - y * Math.sin(perihelion);
        double acrossNode = x * Math.sin(perihelion) + y * Math.cos(perihelion);
        return new double[] {
            alongNode * Math.cos(node) - acrossNode * Math.sin(node) * Math.cos(inclination),
            alongNode * Math.sin(node) + acrossNode * Math.cos(node) * Math.cos(inclination),
            acrossNode * Math.sin(inclination)
        };
    }

    /** Solves Kepler's equation. Planetary orbits are nearly circular, so a few steps are enough. */
    private static double eccentricAnomaly(double meanAnomaly, double eccentricity) {
        double anomaly = meanAnomaly;
        for (int i = 0; i < 10; i++) {
            anomaly -= (anomaly - eccentricity * Math.sin(anomaly) - meanAnomaly) / (1 - eccentricity * Math.cos(anomaly));
        }
        return anomaly;
    }
}
