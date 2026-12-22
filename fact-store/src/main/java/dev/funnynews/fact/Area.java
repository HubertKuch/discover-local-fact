package dev.funnynews.fact;

/** Circle in which a fact makes sense. */
public record Area(double latitude, double longitude, double radiusMeters) {

    private static final double MAX_RADIUS_METERS = 1_000_000;

    public Area {
        if (!(latitude >= -90 && latitude <= 90) || !(longitude >= -180 && longitude <= 180)) {
            throw new IllegalArgumentException("Coordinates out of range");
        }
        if (!(radiusMeters > 0 && radiusMeters <= MAX_RADIUS_METERS)) {
            throw new IllegalArgumentException("Radius must be between 0 and " + MAX_RADIUS_METERS + " m");
        }
    }
}
