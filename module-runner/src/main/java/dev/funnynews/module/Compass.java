package dev.funnynews.module;

/** Turns an angle into a direction that messages can translate. */
public final class Compass {

    private static final String[] DIRECTIONS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

    private Compass() {}

    /** @param azimuth degrees clockwise from the north, 0 to 360 */
    public static String direction(double azimuth) {
        return DIRECTIONS[(int) Math.round(azimuth / 45) % DIRECTIONS.length];
    }
}
